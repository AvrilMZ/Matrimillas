import { Route, Switch } from "wouter";

import { useToken } from "@/TokenContext";
import { DashboardShell } from "@/components/DashboardShell/DashboardShell";
import { RedirectToDefaultPage, RedirectToSignup } from "@/components/RedirectToLogin/RedirectToSignup";
import { CategoryFormScreen } from "@/screens/CategoryFormScreen";
import { ForgotPasswordScreen } from "@/screens/ForgotPasswordScreen";
import { GroupConfigScreen } from "@/screens/GroupConfigScreen";
import { GroupCreateScreen } from "@/screens/GroupCreateScreen.tsx";
import { GroupMembersScreen } from "@/screens/GroupMembersScreen.tsx";
import { GroupScreen } from "@/screens/GroupScreen";
import { LoginScreen } from "@/screens/LoginScreen";
import { MainScreen } from "@/screens/MainScreen";
import { ProfileScreen } from "@/screens/ProfileScreen";
import { ResetPasswordScreen } from "@/screens/ResetPasswordScreen.tsx";
import { SignupScreen } from "@/screens/SignupScreen";
import { TaskCreateScreen } from "@/screens/TaskCreateScreen";
import { TaskDetailsScreen } from "@/screens/TaskDetailsScreen.tsx";
import { TaskSubmissionsScreen } from "@/screens/TaskSubmissionsScreen";
import { TaskSubmitScreen } from "@/screens/TaskSubmitScreen";

import { ProfileUpdateScreen } from "./screens/ProfileUpdateScreen";

export const Navigation = () => {
    const [tokenState] = useToken();
    switch (tokenState.state) {
        case "LOGGED_IN":
        case "REFRESHING":
            return (
                // El shell se monta una sola vez y envuelve todas las pantallas logueadas
                <DashboardShell>
                    <Switch>
                        <Route path="/profile">
                            <ProfileScreen />
                        </Route>
                        <Route path="/profile/update">
                            <ProfileUpdateScreen />
                        </Route>
                        <Route path="/groups/new">
                            <GroupCreateScreen />
                        </Route>
                        <Route path="/groups/:id/members">
                            <GroupMembersScreen />
                        </Route>
                        <Route path="/groups/:id/config/categories/new">
                            <CategoryFormScreen />
                        </Route>
                        <Route path="/groups/:id/config/categories/:categoryName/edit">
                            <CategoryFormScreen />
                        </Route>
                        <Route path="/groups/:id/config">
                            <GroupConfigScreen />
                        </Route>
                        <Route path="/groups/:id/tasks/new">
                            <TaskCreateScreen />
                        </Route>
                        <Route path="/groups/:id/tasks/:taskId/submit">
                            <TaskSubmitScreen />
                        </Route>
                        <Route path="/groups/:id/tasks/:taskId/submissions">
                            <TaskSubmissionsScreen />
                        </Route>
                        <Route path="/groups/:id/tasks/:taskId">
                            <TaskDetailsScreen />
                        </Route>
                        <Route path="/groups/:id">
                            <GroupScreen />
                        </Route>
                        <Route path="/">
                            <MainScreen />
                        </Route>

                        <Route>
                            <RedirectToDefaultPage />
                        </Route>
                    </Switch>
                </DashboardShell>
            );
        case "LOGGED_OUT":
            return (
                <Switch>
                    <Route path="/login">
                        <LoginScreen />
                    </Route>

                    <Route path="/signup">
                        <SignupScreen />
                    </Route>

                    <Route path="/forgot-password">
                        <ForgotPasswordScreen />
                    </Route>

                    <Route path="/reset-password">
                        <ResetPasswordScreen />
                    </Route>

                    <Route>
                        <RedirectToSignup />
                    </Route>
                </Switch>
            );
        default:
            // Make the compiler check this is unreachable
            return tokenState satisfies never;
    }
};