
package service;

import dto.BlockDto;
import dto.ChainCheckResult;
import model.Transfer;

import java.util.List;
import java.util.Optional;

public interface BlockService {

    BlockDto mineBlock();

    ChainCheckResult verifyChain();

    Optional<BlockDto> findById(Long id);

    Optional<BlockDto> findByHash(String hash);

    List<BlockDto> getBlocks(int page, int size);

    long countBlocks();

    long countPendingTransfers();

    List<Transfer> getPendingTransfers();

    List<Transfer> getBlockTransfers(Long blockId);

    List<Transfer> getAddressTransfers(String address);

    int getDifficulty();
}
