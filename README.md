# Particles: livecoding demo

For live demo: in the browser you place balls and give them velocities, press Play, and a Java backend
simulates them and streams the new positions back over a WebSocket 60 times per second.

## Coordinates

- The world is the box `[0, width] x [0, height]`. Ox points right, Oy points up.
- All balls have the same radius (and the same mass).
- Velocities are in world units per second, time step `dt = 1/60` s.

## Protocol: WebSocket `/ws`

### Browser → server, once on Play

```json
{
  "config": {
    "width": 160, "height": 90,
    "radius": 3,
    "restitution": 1,
    "gravity": { "mode": "down", "strength": 9.8 }
  },
  "balls": [
    { "pos": [40, 45], "vel": [25, 0] },
    { "pos": [120, 48], "vel": [-25, 0] }
  ]
}
```

- `restitution`: 1 = perfectly elastic bounce, 0 = no bounce.
- `gravity.mode`: `none`, `down` (constant acceleration `strength` towards −Oy),
  or `mutual` (each pair of balls attracts with acceleration `strength / distance²`).

### Server → browser, every tick

```json
{ "balls": [ { "pos": [40.42, 45], "vel": [25, 0] }, ... ] }
```

Balls come back in the same order. If `World.step` throws, the server sends `{ "error": "..." }` and stops
that simulation. Stop in the browser closes the socket, and the server drops the simulation.

## Stack

- Java 25, Gradle
- Javalin (static `index.html` + WebSocket) + Jackson for JSON
- Frontend: a single static `index.html`: editor, Play/Stop, canvas
