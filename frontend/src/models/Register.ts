import { z } from "zod";

const UsernameSchema = z.string().min(1, "Username must not be empty");

const EmailSchema = z.string().min(1, "Email must not be empty").pipe(z.email("Email must be valid"));

const DisplayNameSchema = z.string().min(3, "Display name must not be empty");

const PasswordSchema = z.string().min(8, "Password must be at least 8 characters");

const RoleSchema = z.string();

export const SignupRequestSchema = z
  .object({
    email: EmailSchema,
    username: UsernameSchema,
    displayName: DisplayNameSchema,
    password: PasswordSchema,
    repeatPassword: PasswordSchema,
    role: RoleSchema,
  })
  .refine((data) => data.password === data.repeatPassword, {
    message: "Passwords do not match",
    path: ["repeatPassword"],
  });

export type SignupRequest = z.infer<typeof SignupRequestSchema>;
