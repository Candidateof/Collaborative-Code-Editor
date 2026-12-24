package com.ac.backend;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Component
public class RoomStore {

    private final Map<String, Room> rooms = new LinkedHashMap<>();
    private final Random random = new Random();

    public Map<String, Room> all() { return rooms; }
    public Room get(String id) { return rooms.get(id); }
    public void put(Room r) { rooms.put(r.id, r); }
    public boolean remove(String id) { return rooms.remove(id) != null; }

    public Room findByCode(String code) {
        if (code == null) return null;
        for (Room r : rooms.values()) {
            if (code.equalsIgnoreCase(r.roomCode)) return r;
        }
        return null;
    }

    /**
     * Generate a 6-character code using unambiguous characters
     * (no I, O, 0, 1). Loop until unique against existing rooms.
     */
    public String generateUniqueCode() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        for (int attempt = 0; attempt < 100; attempt++) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 6; i++) {
                sb.append(chars.charAt(random.nextInt(chars.length())));
            }
            String code = sb.toString();
            if (findByCode(code) == null) return code;
        }
        // Fallback: extremely unlikely to reach, but be safe.
        return Long.toHexString(System.nanoTime()).substring(0, 6).toUpperCase();
    }

    public static class Room {
        public String id;
        public String name;
        public String ownerSub;
        public String ownerEmail;
        public Instant createdAt;
        public String roomCode;

        /**
         * Per-room RBAC: email -> "OWNER" | "EDITOR" | "VIEWER".
         * This is the source of truth for room access, NOT the JWT's
         * realm_access.roles (which is global).
         */
        public Map<String, String> memberRoles = new LinkedHashMap<>();

        public String roleOf(String email) {
            return memberRoles.get(email);
        }
        public boolean isOwner(String email) {
            return "OWNER".equals(roleOf(email));
        }
        public boolean canEdit(String email) {
            String r = roleOf(email);
            return "OWNER".equals(r) || "EDITOR".equals(r);
        }
        public boolean canRead(String email) {
            return memberRoles.containsKey(email);
        }
        public List<Member> members() {
            List<Member> out = new ArrayList<>();
            memberRoles.forEach((email, role) -> {
                Member m = new Member();
                m.email = email;
                m.role = role;
                out.add(m);
            });
            return out;
        }
    }

    public static class Member {
        public String email;
        public String role;
    }
}
