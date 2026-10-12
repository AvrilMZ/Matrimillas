import { Route, Switch } from "wouter";

import { useToken } from "@/TokenContext";
import { RedirectToDefaultPage, RedirectToSignup } from "@/components/RedirectToLogin/RedirectToSignup";
import { ActivityCreateScreen } from "@/screens/ActivityCreateScreen";
import { GroupScreen } from "@/screens/GroupScreen";
import { GroupConfigScreen } from "@/screens/GroupConfigScreen";
import { CategoryFormScreen } from "@/screens/CategoryFormScreen";
import { LoginScreen } from "@/screens/LoginScreen";
import { MainScreen } from "@/screens/MainScreen";
import { ProfileScreen } from "@/screens/ProfileScreen";
import { SignupScreen } from "@/screens/SignupScreen";
import { ForgotPasswordScreen } from "@/screens/ForgotPasswordScreen";
import {ResetPasswordScreen} from "@/screens/ResetPasswordScreen.tsx";
import { GroupMembersScreen } from "@/screens/GroupMembersScreen.tsx";

import { ProfileUpdateScreen } from "./screens/ProfileUpdateScreen";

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
            <Route path="/groups/:id">
              <GroupScreen />
            </Route>
          <Route path="/groups/:id/activities/new">
            <ActivityCreateScreen />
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
