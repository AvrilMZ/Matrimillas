import { useToken } from "@/TokenContext";
import { useLogin } from "@/api/model";
import { TokenDTO } from "@/api/schemas";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { Login } from "@/components/Login/Login";
import { orvalFetcher } from "@/orval-fetcher";

export const LoginScreen = () => {
  const [, setToken] = useToken();
  const { mutate, error } = useLogin({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: (response) => setToken({ state: "LOGGED_IN", tokens: TokenDTO.parse(response.data) }),
    },
  });

  console.log(error?.info);

  return (
    <CommonLayout>
      <Login onSubmit={(data) => mutate({ data })} submitError={error && new Error(error?.info?.title)} />
    </CommonLayout>
  );
};
