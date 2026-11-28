import type { LoginRequest } from "./types";
import { post } from "./client";

export function sendVerificationCode(phone: string): Promise<null> {
  return post<null>("/auth/verification/code/send", { phone });
}

export function loginWithCode(phone: string, code: string): Promise<string> {
  const payload: LoginRequest = { phone, type: 1, code };
  return post<string>("/auth/login", payload);
}

export function loginWithPassword(
  phone: string,
  password: string,
): Promise<string> {
  const payload: LoginRequest = { phone, type: 2, password };
  return post<string>("/auth/login", payload);
}

export function registerWithPassword(
  phone: string,
  password: string,
): Promise<null> {
  return post<null>("/auth/register", { phone, password });
}

export function logout(): Promise<null> {
  return post<null>("/auth/logout");
}
