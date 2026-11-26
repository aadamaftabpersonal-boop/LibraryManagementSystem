package com.lms.service;

import com.lms.domain.member.Member;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** One first-come-first-served waiting list per item, keyed by item ID. */
public class ReservationQueue {

    private final Map<String, List<Member>> waiting = new HashMap<>();

    public void add(String itemId, Member member) {
        waiting.computeIfAbsent(itemId, id -> new ArrayList<>()).add(member);
    }

    public boolean contains(String itemId, String memberId) {
        return waitingFor(itemId).stream().anyMatch(member -> member.getId().equals(memberId));
    }

    /** Members waiting for the item, in the order they reserved it. */
    public List<Member> waitingFor(String itemId) {
        return List.copyOf(waiting.getOrDefault(itemId, List.of()));
    }

    public void remove(String itemId, Member member) {
        List<Member> queue = waiting.get(itemId);
        if (queue != null) {
            queue.remove(member);
        }
    }
}
