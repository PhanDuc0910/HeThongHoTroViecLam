package vn.ansinh.jobsupport.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.ansinh.jobsupport.entity.Message;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {

    @Query("""
            SELECT m FROM Message m
            JOIN FETCH m.sender
            JOIN FETCH m.receiver
            LEFT JOIN FETCH m.application
            WHERE m.sender.id = :userId OR m.receiver.id = :userId
            ORDER BY m.createdAt DESC
            """)
    List<Message> findAllForUser(@Param("userId") Long userId);

    @Query("""
            SELECT m FROM Message m
            JOIN FETCH m.sender
            JOIN FETCH m.receiver
            LEFT JOIN FETCH m.application
            WHERE (m.sender.id = :u1 AND m.receiver.id = :u2)
               OR (m.sender.id = :u2 AND m.receiver.id = :u1)
            ORDER BY m.createdAt ASC
            """)
    List<Message> findConversation(@Param("u1") Long u1, @Param("u2") Long u2);

    @Modifying
    @Query("UPDATE Message m SET m.read = true WHERE m.sender.id = :senderId AND m.receiver.id = :receiverId AND m.read = false")
    int markConversationRead(@Param("senderId") Long senderId, @Param("receiverId") Long receiverId);

    long countByReceiverIdAndReadFalse(Long receiverId);
}
