package com.springdemo.educationsystem.Controller;

import com.springdemo.educationsystem.DTO.ConversationDTO;
import com.springdemo.educationsystem.DTO.MessageDTO;
import com.springdemo.educationsystem.Service.MessageService;
import com.springdemo.educationsystem.Security.AuthInterceptor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
@CrossOrigin("*")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @PostMapping("/send")
    public ResponseEntity<?> sendMessage(
            @RequestBody Map<String, Object> messageData,
            @RequestAttribute(AuthInterceptor.USER_ID) Long senderId) {


        Long receiverId = Long.valueOf(messageData.get("receiverId").toString());
        String content = (String) messageData.get("content");

        // НОВОЕ: ID сообщения, на которое отвечаем (может быть null)
        Long replyToId = messageData.containsKey("replyToId") ?
                Long.valueOf(messageData.get("replyToId").toString()) : null;

        try {
            MessageDTO message = messageService.sendMessage(senderId, receiverId, content, replyToId);
            return ResponseEntity.ok(message);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/conversation/{otherUserId}")
    public ResponseEntity<?> getConversation(
            @PathVariable Long otherUserId,
            @RequestAttribute(AuthInterceptor.USER_ID) Long currentUserId) {



        try {
            List<MessageDTO> messages = messageService.getConversation(currentUserId, otherUserId);
            return ResponseEntity.ok(messages);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/conversations")
    public ResponseEntity<?> getRecentConversations(
            @RequestAttribute(AuthInterceptor.USER_ID) Long currentUserId) {



        try {
            List<ConversationDTO> conversations = messageService.getRecentConversations(currentUserId);
            return ResponseEntity.ok(conversations);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{messageId}/react")
    public ResponseEntity<?> addReaction(
            @PathVariable Long messageId,
            @RequestBody Map<String, String> reactionData,
            @RequestAttribute(AuthInterceptor.USER_ID) Long userId) {


        String reaction = reactionData.get("reaction"); // Может быть null для удаления реакции

        try {
            MessageDTO message = messageService.addReaction(messageId, userId, reaction);
            return ResponseEntity.ok(message);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/unread-count")
    public ResponseEntity<?> getUnreadCount(
            @RequestAttribute(AuthInterceptor.USER_ID) Long currentUserId) {



        try {
            Long unreadCount = messageService.getUnreadCount(currentUserId);
            return ResponseEntity.ok(Map.of("unreadCount", unreadCount));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

}
