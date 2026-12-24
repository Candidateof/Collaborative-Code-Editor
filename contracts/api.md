# AC Platform — One-Day Demo Contract v0.1.0

**Frozen.** Backend and frontend code must match this file. If something
is wrong here, change this file first, commit, then change code.

## Base URLs (browser-visible, via SSH tunnel)
- Frontend:  http://localhost:5173
- Gateway:   http://localhost:8080
- Keycloak:  http://localhost:8081

## Auth (Keycloak)
- Realm: `cdac-ide`
- Client for frontend: `cdac-frontend` (public, PKCE S256)
- OIDC discovery: http://localhost:8081/realms/cdac-ide/.well-known/openid-configuration
- Access token TTL: 8 hours (set in realm for demo)
- Frontend uses `keycloak-js` with Authorization Code Flow + PKCE.
- REST: `Authorization: Bearer <access_token>`
- WS:   `?token=<access_token>` appended to the WS URL

## Test users (Keycloak seeded)
| Username          | Password | Role   |
|-------------------|----------|--------|
| owner@test.local  | owner    | OWNER  |
| editor@test.local | editor   | EDITOR |
| viewer@test.local | viewer   | VIEWER |

## Two-user test on one laptop
Keycloak sessions are per browser profile. Test with:
- Window 1: normal browser, log in as owner@test.local
- Window 2: incognito (or a different browser / profile), log in as editor@test.local
Both open the same room URL. You should see two cursors, two users in the AUL,
edits syncing bidirectionally, and chat from both.

## Error shape (all REST errors)
```json
{
  "timestamp": "ISO-8601",
  "path": "/api/...",
  "code": "ROOM_NOT_FOUND",
  "message": "human readable",
  "requestId": "abc-123"
}
REST endpoints
POST /api/rooms
Request: { "name": "string" }
Response 201:

json
{
  "id": "uuid",
  "name": "string",
  "ownerSub": "string",
  "ownerEmail": "string",
  "createdAt": "ISO-8601"
}
GET /api/rooms
Response 200: array of room objects (same shape as above).

GET /api/rooms/{roomId}
Response 200: one room object.

GET /api/files/rooms/{roomId}/tree
Response 200:

json
{
  "roomId": "uuid",
  "root": {
    "name": "/",
    "path": "",
    "type": "directory",
    "children": [
      { "name": "main.py", "path": "main.py", "type": "file", "size": 12 }
    ]
  }
}
GET /api/files/rooms/{roomId}/files/{path}
Response 200:

json
{
  "path": "main.py",
  "content": "print('hi')\n",
  "lastModified": "ISO-8601"
}

### POST /api/rooms/{roomId}/invites  (OWNER only)
Invite a Gmail address to the room with a role.
Request:  { "email": "editor@test.local", "role": "EDITOR" }
Response 200: { "invited": "editor@test.local", "role": "EDITOR" }
Errors:  403 if caller is not the room OWNER; 409 if email is already the OWNER;
         400 if role is not EDITOR or VIEWER.

### POST /api/rooms/join
Join a room by its 6-character room code.
Request:  { "code": "ABC123" }
Response 200: room object.
Behavior: if the caller is not yet a member, adds them as EDITOR.
Errors:  404 if code is invalid.

### GET /api/rooms/{roomId}/members
List room members with their per-room roles.
Response 200: [ { "email": "owner@test.local", "role": "OWNER" }, ... ]

### DELETE /api/files/rooms/{roomId}/files/{path}  (OWNER only)
Delete a file. 204 on success. 403 if caller is not the OWNER.

PUT /api/files/rooms/{roomId}/files/{path}
Request: { "content": "string" }
Response 200: same as GET.
Errors: 403 if VIEWER.

POST /api/ai/debug (demo stub)
Response 503:

json
{ "code": "AI_DISABLED", "message": "AI debugging unavailable in demo" }
WebSocket — collaboration (Yjs)
URL: ws://localhost:8080/ws/collab/{roomId}/{docName}?token=<jwt>

{docName} is the Yjs doc name. Use {roomId}:{path} for per-file docs.
For a single-file demo (main.py) that means {roomId}:main.py.

Gateway validates the JWT before upgrading.

Yjs server is at ws://yjs:1234 internally, receives the path with the
/ws/collab prefix stripped.

Client example:

js
new WebsocketProvider(
  'ws://localhost:8080/ws/collab',
  `${roomId}:${path}`,
  ydoc,
  { params: { token: jwt } }
)
Awareness fields:

user.sub (Keycloak subject)

user.email

user.displayName

user.color (assigned per user per room, stable across reconnects)

cursor (Yjs cursor object)

selection (Yjs selection object)

WebSocket — chat (JSON envelope)
URL: ws://localhost:8080/ws/chat/{roomId}?token=<jwt>

Server sends on connect (history, from memory):

json
{ "op": "chat.history", "roomId": "uuid", "ts": 1700000000000,
  "payload": { "messages": [ /* chat.message payloads */ ] } }
Client sends:

json
{ "op": "chat.message", "roomId": "uuid", "ts": 1700000000000,
  "payload": { "body": "hello" } }
Server broadcasts (to all sessions in the room, including sender):

json
{ "op": "chat.message", "roomId": "uuid", "ts": 1700000000000,
  "payload": {
    "id": "m-abc123",
    "sender": { "sub": "...", "email": "...", "displayName": "...", "role": "EDITOR" },
    "body": "hello",
    "ts": 1700000000000
  } }
Execution — client-side Pyodide (Python only)
There is NO server-side execution endpoint. Execution happens in the
browser using Pyodide (Python 3.11 WASM).

Frontend loads Pyodide from CDN on first use:

Script: https://cdn.jsdelivr.net/pyodide/v0.25.0/full/pyodide.js

Call loadPyodide({ indexURL: "https://cdn.jsdelivr.net/pyodide/v0.25.0/full/" })

Run the current editor content:

js
const py = await loadPyodide({ indexURL: ".../full/" });
py.setStdout({ batched: s => appendOutput(s) });
py.setStderr({ batched: s => appendOutput(s) });
await py.runPythonAsync(editorContent);
Display in the bottom console panel:

stdout

stderr

exit code (0 on success, non-zero on exception)

wall-clock duration in ms

Python has no network access (Pyodide sandbox). Infinite loops block the
tab; document "reload page to recover."

## RBAC (per-room)
Roles are stored per-room on the Room object (`memberRoles` map).
The JWT's `realm_access.roles` (global Keycloak role) is NOT used for
room-level decisions. The invite flow and join-by-code write into
`memberRoles`, and all API checks read from it.

| Role   | read | edit file | delete file | invite | chat | run |
|--------|------|-----------|-------------|--------|------|-----|
| OWNER  | yes  | yes       | yes         | yes    | yes  | yes |
| EDITOR | yes  | yes       | no          | no     | yes  | yes |
| VIEWER | yes  | no        | no          | no     | yes  | yes |

### Room listing
`GET /api/rooms` filters by membership. A user sees only rooms where their
email is in the room's `memberRoles`. A user who is invited but has not
logged in yet sees nothing; after login their email is matched and the
room appears.

### Room access model
- Create: any logged-in user becomes OWNER of the new room.
- Invite: OWNER adds an email with a role.
- Join by code: valid code grants EDITOR (owner can downgrade via invite).
- Every GET/PUT/DELETE on files checks the caller's email against the room's
  `memberRoles`. The JWT realm role is ignored.
