const TOKEN_KEY = "rxbridge_token";
const ROLE_KEY = "rxbridge_role";
const NAME_KEY = "rxbridge_name";

export function saveSession(token: string, role: string, name: string) {
  localStorage.setItem(TOKEN_KEY, token);
  localStorage.setItem(ROLE_KEY, role);
  localStorage.setItem(NAME_KEY, name);
}

export function clearSession() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(ROLE_KEY);
  localStorage.removeItem(NAME_KEY);
}

export function getRole(): string | null {
  if (typeof window === "undefined") return null;
  return localStorage.getItem(ROLE_KEY);
}

export function getName(): string | null {
  if (typeof window === "undefined") return null;
  return localStorage.getItem(NAME_KEY);
}

export function isAuthenticated(): boolean {
  return typeof window !== "undefined" && !!localStorage.getItem(TOKEN_KEY);
}

export function isStaff(): boolean {
  const role = getRole();
  return role === "PRESCRIBER" || role === "MANAGER" || role === "DEVELOPER";
}
