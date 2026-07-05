// Used only by Server Components (SSR data fetching). Deliberately separate
// from NEXT_PUBLIC_API_BASE_URL in lib/api.ts: that one is baked into the
// client bundle at build time and must be the URL the *browser* can reach
// (http://localhost:8081 outside the docker network). This one is read at
// request time inside the Next.js server process itself, which — in
// docker-compose — must reach patient-system over the internal network by
// its service name, not "localhost".
export const SERVER_API_BASE = process.env.API_INTERNAL_BASE_URL ?? "http://localhost:8081";
