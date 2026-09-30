import { Route, Switch } from "wouter";

import { RedirectToDefaultPage, RedirectToSignup } from "@/components/RedirectToLogin/RedirectToSignup";
import { LoginScreen } from "@/screens/LoginScreen";
import { MainScreen } from "@/screens/MainScreen";
import { ProfileScreen } from "@/screens/ProfileScreen";
import { SignupScreen } from "@/screens/SignupScreen";
import { useToken } from "@/services/TokenContext";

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
