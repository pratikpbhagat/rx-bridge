package com.rxbridge.patient.service;

import com.rxbridge.patient.domain.Message;
import com.rxbridge.patient.repository.MessageRepository;
import com.rxbridge.patient.security.RlsSessionConfigurer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class MessagingService {

    private final MessageRepository messageRepository;
    private final RlsSessionConfigurer rlsSessionConfigurer;

    public MessagingService(MessageRepository messageRepository, RlsSessionConfigurer rlsSessionConfigurer) {
        this.messageRepository = messageRepository;
        this.rlsSessionConfigurer = rlsSessionConfigurer;
    }

    @Transactional(readOnly = true)
    public List<Message> forPatient(UUID patientId) {
        rlsSessionConfigurer.applyForCurrentActor();
        return messageRepository.findByPatientIdOrderByCreatedAtAsc(patientId);
    }

    @Transactional
    public Message sendFromPatient(UUID patientId, String body) {
        rlsSessionConfigurer.applyForCurrentActor();
        Message message = new Message();
        message.setPatientId(patientId);
        message.setSenderType(Message.SenderType.patient);
        message.setBody(body);
        return messageRepository.save(message);
    }

    @Transactional
    public Message sendFromStaff(UUID patientId, UUID staffId, String body) {
        rlsSessionConfigurer.applyForCurrentActor();
        Message message = new Message();
        message.setPatientId(patientId);
        message.setStaffId(staffId);
        message.setSenderType(Message.SenderType.staff);
        message.setBody(body);
        return messageRepository.save(message);
    }
}
