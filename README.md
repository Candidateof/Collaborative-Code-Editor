# AC Platform — One-Day Demo

Collaborative Coding Platform — Advanced Computing (AC) tier demo.
SRS: SRS-CDAC-PGCP-2026-01 v2.0 (AC sections).

## Real in this demo
- Spring Cloud Gateway with Keycloak JWT validation
- Backend: rooms, files, chat WebSocket
- Yjs CRDT collaboration server
- React + Monaco + Yjs frontend
- Login with Keycloak (local users owner/editor/viewer)
- Client-side Pyodide execution for Python

## Stubbed / cut for one-day demo
- Google OAuth IdP: configured in realm export, not tested live
- Counting Bloom filter (FR-AC-003): DB lookup instead
- SeaweedFS (FR-AC-007): local directory `/data/rooms/{roomId}/files/`
- Rootless Podman execution (FR-AC-012): replaced by client-side Pyodide
- LSP proxy (FR-AC-010): Monaco syntax highlighting only
- WASM for Java/C++ (FR-AC-011): Python only via Pyodide
- RabbitMQ (FR-AC-009): in-memory WebSocket broadcast for chat
- JGit / CRDT snapshots (FR-AC-008): not implemented
- Telemetry / Kafka: not implemented
- Repair Orchestrator (FR-AI-002/003): stub returns 503 (AI_DISABLED)

## Run (on the VM)
    cd ~/ac-platform/platform/docker
    docker compose up -d --build

## Run (from your laptop)
    ssh -p 2222 \
        -L 5173:localhost:5173 \
        -L 8080:localhost:8080 \
        -L 8081:localhost:8081 \
        archuser@localhost

Then open http://localhost:5173 in your browser.

## Demo script
1. Open normal Chrome window → http://localhost:5173 → login owner@test.local / owner
2. Create room "demo" → lands on /rooms/{roomId}
3. Copy the URL from the address bar
4. Open Chrome incognito → same URL → login editor@test.local / editor
5. Both windows now show the same room with the same file open
6. Type in window 1 → appears in window 2 with owner's cursor
7. Type in window 2 → appears in window 1 with editor's cursor
8. Chat in the right drawer from either window → both see it
9. Click Run in either window → Pyodide loads → prints output
10. (optional) Open a third window as viewer@test.local → read-only
