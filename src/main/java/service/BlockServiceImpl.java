
package service;

import dto.BlockDto;
import dto.ChainCheckResult;
import exception.ValidationException;
import model.Block;
import model.Transfer;
import model.Wallet;
import repository.BlockRepository;
import repository.TransferRepository;
import repository.WalletRepository;
import util.HashUtil;
import util.TransactionManager;

import java.math.BigDecimal;
import java.sql.Connection;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

public class BlockServiceImpl implements BlockService {

    private static final String GENESIS_HASH = "0".repeat(64);
    private static final int LIST_LIMIT = 50;

    private final TransactionManager transactionManager;
    private final BlockRepository blockRepository;
    private final TransferRepository transferRepository;
    private final WalletRepository walletRepository;
    private final int difficulty;
    private final String prefix;

    public BlockServiceImpl(TransactionManager transactionManager, BlockRepository blockRepository,
                            TransferRepository transferRepository, WalletRepository walletRepository, int difficulty) {
        this.transactionManager = transactionManager;
        this.blockRepository = blockRepository;
        this.transferRepository = transferRepository;
        this.walletRepository = walletRepository;
        this.difficulty = difficulty;
        this.prefix = "0".repeat(difficulty);
    }

    @Override
    public BlockDto mineBlock() {
        return transactionManager.inTransaction(connection -> {
            String prevHash = blockRepository.findLastForUpdate(connection)
                    .map(Block::getHash)
                    .orElse(GENESIS_HASH);

            List<Transfer> transfers = transferRepository.findPendingForUpdate(connection);
            if (transfers.isEmpty()) {
                throw new ValidationException("Нет неподтверждённых переводов для майнинга");
            }

            String transfersHash = hashTransfers(transfers);
            long createdAt = System.currentTimeMillis();
            long nonce = 0;
            String hash;

            while (true) {
                hash = HashUtil.sha256(prevHash + "|" + createdAt + "|" + transfersHash + "|" + nonce);
                if (hash.startsWith(prefix)) {
                    break;
                }
                if (nonce == Long.MAX_VALUE) {
                    createdAt = System.currentTimeMillis();
                    nonce = 0;
                } else {
                    nonce++;
                }
            }

            Block block = Block.builder()
                    .prevHash(prevHash)
                    .hash(hash)
                    .nonce(nonce)
                    .createdAt(createdAt)
                    .build();
            blockRepository.save(connection, block);

            List<Long> transferIds = new ArrayList<>(transfers.size());
            for (Transfer transfer : transfers) {
                transferIds.add(transfer.getId());
            }
            transferRepository.bindToBlock(connection, block.getId(), transferIds);
            creditRecipients(connection, transfers);

            return BlockDto.builder()
                    .id(block.getId())
                    .hash(block.getHash())
                    .prevHash(block.getPrevHash())
                    .nonce(block.getNonce())
                    .createdAt(new Date(block.getCreatedAt()))
                    .transfersCount(transferIds.size())
                    .build();
        });
    }

    private void creditRecipients(Connection connection, List<Transfer> transfers) {
        Map<String, BigDecimal> credits = new TreeMap<>();
        for (Transfer transfer : transfers) {
            if (transfer.getToUserId() == null) {
                continue;
            }
            String key = String.format("%019d:%019d", transfer.getToUserId(), transfer.getCoinId());
            credits.merge(key, transfer.getAmount(), BigDecimal::add);
        }
        for (Map.Entry<String, BigDecimal> credit : credits.entrySet()) {
            String[] ids = credit.getKey().split(":");
            Long userId = Long.parseLong(ids[0]);
            Long coinId = Long.parseLong(ids[1]);
            BigDecimal current = walletRepository.findForUpdate(connection, userId, coinId)
                    .map(Wallet::getAmount)
                    .orElse(BigDecimal.ZERO);
            walletRepository.upsert(connection, userId, coinId,
                    current.add(credit.getValue()).setScale(8, RoundingMode.HALF_UP));
        }
    }

    @Override
    public ChainCheckResult verifyChain() {
        return transactionManager.inTransaction(connection -> {
            List<Block> chain = blockRepository.findAllAsc(connection);
            if (chain.isEmpty()) {
                return ChainCheckResult.builder()
                        .valid(true)
                        .checkedBlocks(0)
                        .message("Цепь пуста: ни одного блока ещё не смайнено")
                        .build();
            }

            String expectedPrev = GENESIS_HASH;
            int checked = 0;

            for (Block block : chain) {
                checked++;

                if (!expectedPrev.equals(block.getPrevHash())) {
                    return ChainCheckResult.builder()
                            .valid(false)
                            .checkedBlocks(checked)
                            .brokenBlockId(block.getId())
                            .message("Нарушена связь с предыдущим блоком в блоке #" + block.getId())
                            .build();
                }

                List<Transfer> transfers = transferRepository.findByBlockId(connection, block.getId());
                if (transfers.isEmpty()) {
                    return ChainCheckResult.builder()
                            .valid(false)
                            .checkedBlocks(checked)
                            .brokenBlockId(block.getId())
                            .message("В блоке #" + block.getId() + " отсутствуют привязанные переводы")
                            .build();
                }

                String transfersHash = hashTransfers(transfers);
                String actualHash = HashUtil.sha256(block.getPrevHash() + "|" + block.getCreatedAt() + "|" + transfersHash + "|" + block.getNonce());

                if (!actualHash.equals(block.getHash())) {
                    return ChainCheckResult.builder()
                            .valid(false)
                            .checkedBlocks(checked)
                            .brokenBlockId(block.getId())
                            .message("Обнаружена подмена данных: хеш блока #" + block.getId() + " не совпадает")
                            .build();
                }

                if (!actualHash.startsWith(prefix)) {
                    return ChainCheckResult.builder()
                            .valid(false)
                            .checkedBlocks(checked)
                            .brokenBlockId(block.getId())
                            .message("Блок #" + block.getId() + " не соответствует сложности PoW")
                            .build();
                }

                expectedPrev = block.getHash();
            }

            return ChainCheckResult.builder()
                    .valid(true)
                    .checkedBlocks(checked)
                    .message("Целостность подтверждена: проверено блоков — " + checked)
                    .build();
        });
    }

    @Override
    public Optional<BlockDto> findById(Long id) {
        return blockRepository.findById(id).map(this::toDto);
    }

    @Override
    public Optional<BlockDto> findByHash(String hash) {
        return blockRepository.findByHash(hash).map(this::toDto);
    }

    @Override
    public List<BlockDto> getBlocks(int page, int size) {
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, Math.min(size, 50));
        return blockRepository.findAll(safeSize, (safePage - 1) * safeSize);
    }

    @Override
    public long countBlocks() {
        return blockRepository.count();
    }

    @Override
    public long countPendingTransfers() {
        return transferRepository.countPending();
    }

    @Override
    public List<Transfer> getPendingTransfers() {
        return transferRepository.findPending(LIST_LIMIT);
    }

    @Override
    public List<Transfer> getBlockTransfers(Long blockId) {
        return blockId == null ? List.of() : transferRepository.findWithCoinByBlockId(blockId);
    }

    @Override
    public List<Transfer> getAddressTransfers(String address) {
        if (address == null || address.isBlank()) {
            return List.of();
        }
        return transferRepository.findByAddress(address.trim(), LIST_LIMIT);
    }

    @Override
    public int getDifficulty() {
        return difficulty;
    }

    private BlockDto toDto(Block block) {
        return BlockDto.builder()
                .id(block.getId())
                .hash(block.getHash())
                .prevHash(block.getPrevHash())
                .nonce(block.getNonce())
                .createdAt(new Date(block.getCreatedAt()))
                .transfersCount(transferRepository.findWithCoinByBlockId(block.getId()).size())
                .build();
    }

    private String hashTransfers(List<Transfer> transfers) {
        List<Transfer> sorted = new ArrayList<>(transfers);
        sorted.sort(Comparator.comparing(Transfer::getId));

        StringBuilder sb = new StringBuilder();
        for (Transfer t : sorted) {
            sb.append("TRANSFER:")
                    .append(t.getId()).append('|')
                    .append(t.getFromAddress()).append('|')
                    .append(t.getToAddress()).append('|')
                    .append(t.getCoinId()).append('|')
                    .append(t.getAmount() == null ? "0" : t.getAmount().stripTrailingZeros().toPlainString()).append('|')
                    .append(t.getCreatedAt()).append(';');
        }
        return HashUtil.sha256(sb.toString());
    }
}
