# High-Scale Redis & Ephemeral Live Chat Blueprint (200k+ Users, 1,000–2,000 Concurrent Live)

> **Security Rule:** The Android app **never** connects directly to Redis. Redis sits safely behind your Node.js / Express (or Socket.IO) backend API, which authenticates student Firebase ID tokens before serving cached syllabus payloads or relaying live chat messages.

## 1. Read-Through Catalog Cache (Eliminates 95% of Firestore Reads)

When 200,000 students open batches before exams, serve catalog trees through Redis first:

```text
GET /api/v1/batches/:batchId/subjects
  1. Verify Firebase Auth ID token
  2. Check Redis key: catalog:batch:{batchId}:subjects (TTL = 600s)
  3. Cache HIT  -> return JSON in ~5ms (0 Firestore reads)
  4. Cache MISS -> fetch Firestore /batches/{batchId}/subjects ordered by orderIndex
                   store in Redis with EX 600 -> return JSON
```

**Admin invalidation:** Whenever an Admin publishes or edits a chapter/lecture, call `DEL catalog:batch:{batchId}:*` so updates appear immediately.

## 2. Live Chat Architecture (Zero Permanent Firestore Bloat)

Writing 2,000 concurrent students' chat straight into Firestore causes ~333 writes/s and ~666,000 reads/s. Instead, route live chat through **Socket.IO + Redis Pub/Sub**:

```text
Student App (WS) ──▶ Socket Gateway Cluster ──▶ Redis Pub/Sub (live:{sessionId})
                            │
                            ├─ Rate limit: INCR rl:{sessionId}:{uid} EX 2  (max 1 msg / 2s)
                            ├─ Ring buffer: LPUSH chat:{sessionId} msg + LTRIM 0 99
                            ├─ Viewer count: SADD viewers:{sessionId} uid + EX 30 (broadcast every 5s)
                            └─ Batch emit: flush queued messages to room every 250ms
```

### Auto-Delete After Live Session Ends
When the teacher switches `live_sessions/{sessionId}.status` to `"ENDED"`:
1. Emit `{ type: "SESSION_ENDED" }` to the Socket room.
2. Disconnect chat publishers.
3. Run:
   ```redis
   DEL chat:{sessionId}
   DEL viewers:{sessionId}
   EXPIRE chat:{sessionId}:archive 0
   ```
   (Safety net: also set `EXPIRE chat:{sessionId} 14400` on session start so abandoned rooms auto-purge after 4 hours even if a server crashes.)

## 3. Recommended Backend Endpoints (Phase B)
- `GET /api/v1/batches/:batchId/subjects` — cached subject list
- `GET /api/v1/batches/:batchId/subjects/:subjectId/chapters?cursor=&limit=20` — paginated chapters
- `POST /api/v1/live/:sessionId/end` — Admin-only endpoint that flips Firestore status to `ENDED` and purges Redis room keys
- `WS /ws/live/:sessionId` — Firebase-token-authenticated Socket.IO room with slow mode & profanity filter

## 4. Firestore Indexes Required at Scale
- Collection group `subjects`: `orderIndex ASC`
- Collection group `chapters`: `orderIndex ASC`
- Collection group `lectures`: `orderIndex ASC`
- Collection group `live_sessions`: `scheduledStartMillis DESC`
