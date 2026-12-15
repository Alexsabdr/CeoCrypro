package service;

import dto.ChatMessageDto;
import dto.TicketDto;
import exception.ValidationException;
import model.Role;
import model.StoredFile;
import model.SupportTicket;
import model.TicketMessage;
import model.TicketStatus;
import model.User;
import repository.FileRepository;
import repository.SupportTicketRepository;
import repository.TicketMessageRepository;
import repository.UserRepository;
import util.DateFormatter;
import util.TransactionManager;

import java.util.List;
import java.util.stream.Collectors;

public class SupportServiceImpl implements SupportService {

    private static final int MAX_SUBJECT_LENGTH = 128;
    private static final int MAX_TEXT_LENGTH = 5000;

    private final TransactionManager transactionManager;
    private final SupportTicketRepository ticketRepository;
    private final TicketMessageRepository messageRepository;
    private final UserRepository userRepository;
    private final FileRepository fileRepository;

    public SupportServiceImpl(TransactionManager transactionManager,
                              SupportTicketRepository ticketRepository,
                              TicketMessageRepository messageRepository,
                              UserRepository userRepository,
                              FileRepository fileRepository) {
        this.transactionManager = transactionManager;
        this.ticketRepository = ticketRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.fileRepository = fileRepository;
    }

    @Override
    public TicketDto createTicket(Long userId, String subject, String text) {
        if (subject == null || subject.isBlank()) {
            throw new ValidationException("Укажите тему обращения");
        }
        String cleanSubject = subject.trim();
        if (cleanSubject.length() > MAX_SUBJECT_LENGTH) {
            throw new ValidationException("Тема не должна превышать " + MAX_SUBJECT_LENGTH + " символов");
        }
        String cleanText = validateText(text);

        User author = userRepository.findById(userId)
                .orElseThrow(() -> new ValidationException("Пользователь не найден"));

        SupportTicket ticket = transactionManager.inTransaction(connection -> {
            SupportTicket created = SupportTicket.builder()
                    .userId(userId)
                    .user(author)
                    .subject(cleanSubject)
                    .build();
            ticketRepository.save(connection, created);

            TicketMessage firstMessage = TicketMessage.builder()
                    .ticketId(created.getId())
                    .senderId(userId)
                    .text(cleanText)
                    .build();
            messageRepository.save(connection, firstMessage);
            return created;
        });

        return toTicketDto(ticket);
    }

    @Override
    public List<TicketDto> getUserTickets(Long userId) {
        return ticketRepository.findByUser(userId).stream()
                .map(this::toTicketDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<TicketDto> getTickets(TicketStatus status) {
        List<SupportTicket> tickets = (status == null)
                ? ticketRepository.findAll()
                : ticketRepository.findByStatus(status);
        return tickets.stream()
                .map(this::toTicketDto)
                .collect(Collectors.toList());
    }

    @Override
    public TicketDto getTicket(Long ticketId, Long userId, boolean isAdmin) {
        return toTicketDto(findAllowedTicket(ticketId, userId, isAdmin));
    }

    @Override
    public List<ChatMessageDto> getMessages(Long ticketId, Long userId, boolean isAdmin, Long afterId) {
        findAllowedTicket(ticketId, userId, isAdmin);
        List<TicketMessage> messages = (afterId == null)
                ? messageRepository.findByTicket(ticketId)
                : messageRepository.findAfter(ticketId, afterId);

        return messages.stream()
                .map(m -> toMessageDto(m, userId))
                .collect(Collectors.toList());
    }

    @Override
    public ChatMessageDto sendMessage(Long ticketId, Long userId, boolean isAdmin, String text, Long fileId) {
        SupportTicket ticket = findAllowedTicket(ticketId, userId, isAdmin);
        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new ValidationException("Обращение уже закрыто");
        }

        String cleanText = validateText(text);
        User sender = userRepository.findById(userId)
                .orElseThrow(() -> new ValidationException("Пользователь не найден"));

        StoredFile file = (fileId != null) ? fileRepository.findById(fileId).orElse(null) : null;
        TicketStatus nextStatus = isAdmin ? TicketStatus.ANSWERED : TicketStatus.OPEN;

        TicketMessage saved = transactionManager.inTransaction(connection -> {
            TicketMessage message = TicketMessage.builder()
                    .ticketId(ticketId)
                    .senderId(userId)
                    .fileId(fileId)
                    .text(cleanText)
                    .sender(sender)
                    .file(file)
                    .build();
            messageRepository.save(connection, message);
            ticketRepository.updateStatus(connection, ticketId, nextStatus);
            return message;
        });

        return toMessageDto(saved, userId);
    }

    @Override
    public void closeTicket(Long ticketId, Long userId, boolean isAdmin) {
        SupportTicket ticket = findAllowedTicket(ticketId, userId, isAdmin);
        if (ticket.getStatus() == TicketStatus.CLOSED) {
            return;
        }
        ticketRepository.close(ticketId);
    }

    private SupportTicket findAllowedTicket(Long ticketId, Long userId, boolean isAdmin) {
        SupportTicket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ValidationException("Обращение не найдено"));
        if (!isAdmin && !ticket.getUserId().equals(userId)) {
            throw new ValidationException("Обращение не найдено");
        }
        return ticket;
    }

    private String validateText(String text) {
        if (text == null || text.isBlank()) {
            throw new ValidationException("Введите сообщение");
        }
        String trimmed = text.trim();
        if (trimmed.length() > MAX_TEXT_LENGTH) {
            throw new ValidationException("Сообщение слишком длинное");
        }
        return trimmed;
    }

    private TicketDto toTicketDto(SupportTicket ticket) {
        return TicketDto.builder()
                .id(ticket.getId())
                .subject(ticket.getSubject())
                .status(ticket.getStatus())
                .username(ticket.getUser() != null ? ticket.getUser().getUsername() : "")
                .createdAt(DateFormatter.format(ticket.getCreatedAt()))
                .build();
    }

    private ChatMessageDto toMessageDto(TicketMessage message, Long currentUserId) {
        boolean fromAdmin = message.getSender() != null && message.getSender().getRole() == Role.ADMIN;
        String senderName = message.getSender() != null ? message.getSender().getUsername() : "";
        String fileName = message.getFile() != null ? message.getFile().getOriginalName() : null;

        return ChatMessageDto.builder()
                .id(message.getId())
                .senderUsername(senderName)
                .fromAdmin(fromAdmin)
                .mine(currentUserId != null && currentUserId.equals(message.getSenderId()))
                .text(message.getText())
                .fileId(message.getFileId())
                .fileName(fileName)
                .createdAt(DateFormatter.format(message.getCreatedAt()))
                .build();
    }
}
