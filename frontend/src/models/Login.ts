import { z } from "zod";

const UsernameSchema = z.string().min(1, "Username must not be empty");

export const SignupRequestSchema = z.object({
  username: UsernameSchema,
  password: z.string().min(8, "Password must be at least 8 characters"),
  role: z.string(),
});

export type SignupRequest = z.infer<typeof SignupRequestSchema>;

export const LoginRequestSchema = z.object({
  username: UsernameSchema,
  /**
   * Less strict than sign-up, to allow users to log in with
   * passwords that can't be created from this frontend */
  password: z.string().min(1, "Password must not be empty"),
});

export type LoginRequest = z.infer<typeof LoginRequestSchema>;

export const AuthResponseSchema = z.object({
  accessToken: z.string().min(1),
  refreshToken: z.string().min(1),
});

export type AuthResponse = z.infer<typeof AuthResponseSchema>;
