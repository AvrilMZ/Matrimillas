import { z } from "zod";

const UsernameSchema = z
    .string()
    .min(1, "Username must not be empty");

const EmailSchema = z
    .string()
    .min(1, "Email must not be empty");

const PasswordSchema = z
    .string()
    .min(8, "Password must be at least 8 characters");

const RoleSchema = z.string();

export const SignupRequestSchema = z.object({
    email: EmailSchema,
    username: UsernameSchema,
    password: PasswordSchema,
    repeatPassword: PasswordSchema,
    role: RoleSchema,
});

export type SignupRequest = z.infer<typeof SignupRequestSchema>;