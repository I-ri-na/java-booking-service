package com.booking.service;

import com.booking.entity.Booking;
import com.booking.entity.Client;
import com.booking.jms.AuditMessageFields;
import com.booking.jms.AuditMessageProducer;
import com.booking.repository.BookingRepository;
import com.booking.repository.ClientRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class ClientService {

    @Autowired private ClientRepository clientRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private AuditMessageProducer auditProducer;

    @Transactional(readOnly = true)
    public List<Client> getAllClients() {
        return clientRepository.findAll(Sort.by("id"));
    }

    @Transactional(readOnly = true)
    public Client getClientById(Integer id) {
        return clientRepository.findById(id).orElse(null);
    }

    public Client saveClient(Client client) {
        if (client.getId() == null) {
            return addClient(client);
        }
        return updateClient(client.getId(), client);
    }

    public Client addClient(Client data) {
        normalizeAndValidate(data);
        checkUnique(data.getPhone(), data.getEmail(), null);

        Client client = new Client();
        client.setName(data.getName());
        client.setPhone(data.getPhone());
        client.setEmail(data.getEmail());
        Client saved = clientRepository.saveAndFlush(client);
        auditProducer.send(AuditMessageFields.TYPE_CLIENT, saved.getId(),
                AuditMessageFields.ACTION_CREATE, Map.of(), toMap(saved));
        return saved;
    }

    public Client updateClient(Integer id, Client data) {
        Client existing = clientRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Клиент с id " + id + " не найден"));
        Map<String, Object> oldValues = toMap(existing);
        normalizeAndValidate(data);
        checkUnique(data.getPhone(), data.getEmail(), id);

        existing.setName(data.getName());
        existing.setPhone(data.getPhone());
        existing.setEmail(data.getEmail());
        Client saved = clientRepository.saveAndFlush(existing);
        auditProducer.send(AuditMessageFields.TYPE_CLIENT, saved.getId(),
                AuditMessageFields.ACTION_UPDATE, oldValues, toMap(saved));
        return saved;
    }

    public void deleteClient(Integer id) {
        Client client = clientRepository.findById(id).orElse(null);
        if (client == null) {
            return;
        }
        Map<String, Object> oldValues = toMap(client);
        List<Booking> bookings = bookingRepository.findByClientIdOrderByCheckInAsc(id);
        for (Booking booking : bookings) {
            auditProducer.send(AuditMessageFields.TYPE_BOOKING, booking.getId(),
                    AuditMessageFields.ACTION_DELETE, BookingService.toMap(booking), Map.of());
        }
        clientRepository.delete(client);
        auditProducer.send(AuditMessageFields.TYPE_CLIENT, id,
                AuditMessageFields.ACTION_DELETE, oldValues, Map.of());
    }

    private void normalizeAndValidate(Client client) {
        client.setName(trim(client.getName()));
        client.setPhone(trim(client.getPhone()));
        client.setEmail(trim(client.getEmail()));
        if (client.getName().isEmpty() || client.getPhone().isEmpty() || client.getEmail().isEmpty()) {
            throw new BusinessException("Заполните имя, телефон и email");
        }
    }

    private void checkUnique(String phone, String email, Integer excludeId) {
        boolean phoneTaken = excludeId == null
                ? clientRepository.existsByPhone(phone)
                : clientRepository.existsByPhoneAndIdNot(phone, excludeId);
        if (phoneTaken) {
            throw new BusinessException("Клиент с телефоном " + phone + " уже существует");
        }
        boolean emailTaken = excludeId == null
                ? clientRepository.existsByEmail(email)
                : clientRepository.existsByEmailAndIdNot(email, excludeId);
        if (emailTaken) {
            throw new BusinessException("Клиент с email " + email + " уже существует");
        }
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static Map<String, Object> toMap(Client client) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("name", client.getName());
        values.put("phone", client.getPhone());
        values.put("email", client.getEmail());
        return values;
    }
}
