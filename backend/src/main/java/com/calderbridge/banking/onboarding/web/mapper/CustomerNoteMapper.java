package com.calderbridge.banking.onboarding.web.mapper;

import com.calderbridge.banking.onboarding.domain.CustomerNote;
import com.calderbridge.banking.onboarding.web.dto.NoteResponse;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class CustomerNoteMapper {

    /** {@code names} turns the recorded username into the person's name. */
    public NoteResponse toResponse(CustomerNote note, Map<String, String> names) {
        NoteResponse response = new NoteResponse();
        response.setId(note.getId());
        response.setType(note.getType().name());
        response.setSubject(note.getSubject());
        response.setDetail(note.getDetail());
        response.setOccurredAt(note.getOccurredAt());
        response.setRecordedBy(note.getCreatedBy() == null ? null
                : names.getOrDefault(note.getCreatedBy(), note.getCreatedBy()));
        return response;
    }

    public List<NoteResponse> toResponses(List<CustomerNote> notes, Map<String, String> names) {
        List<NoteResponse> responses = new ArrayList<>(notes.size());
        for (CustomerNote note : notes) {
            responses.add(toResponse(note, names));
        }
        return responses;
    }
}
