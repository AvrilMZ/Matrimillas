import { Route, Switch } from "wouter";

import { useToken } from "@/TokenContext";
import { RedirectToDefaultPage, RedirectToSignup } from "@/components/RedirectToLogin/RedirectToSignup";
import { TaskCreateScreen } from "@/screens/TaskCreateScreen";
import { CategoryFormScreen } from "@/screens/CategoryFormScreen";
import { ForgotPasswordScreen } from "@/screens/ForgotPasswordScreen";
import { GroupConfigScreen } from "@/screens/GroupConfigScreen";
import { GroupScreen } from "@/screens/GroupScreen";
import { LoginScreen } from "@/screens/LoginScreen";
import { MainScreen } from "@/screens/MainScreen";
import { ProfileScreen } from "@/screens/ProfileScreen";
import { SignupScreen } from "@/screens/SignupScreen";
import { GroupMembersScreen } from "@/screens/GroupMembersScreen.tsx";
import { ResetPasswordScreen } from "@/screens/ResetPasswordScreen.tsx";
import { ProfileUpdateScreen } from "./screens/ProfileUpdateScreen";
import { GroupCreateScreen } from "@/screens/GroupCreateScreen.tsx";
import {TaskDetailsScreen} from "@/screens/TaskDetailsScreen.tsx";
import { TaskSubmitScreen } from "@/screens/TaskSubmitScreen";
import { TaskSubmissionsScreen } from "@/screens/TaskSubmissionsScreen";

export const Navigation = () => {
  const [tokenState] = useToken();
  switch (tokenState.state) {
    case "LOGGED_IN":
    case "REFRESHING":
      return (
        <Switch>
          <Route path="/profile">
            <ProfileScreen />
          </Route>
          <Route path="/profile/update">
            <ProfileUpdateScreen />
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
            <Route path="/groups/new">
                <GroupCreateScreen />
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
