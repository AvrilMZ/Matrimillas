import { QueryBoundary } from "@/components/QueryBoundary/QueryBoundary";

import { BrandDetail } from "../components/BrandDetail/BrandDetail";
import { CommonLayout } from "../components/CommonLayout/CommonLayout";
import { useBrand } from "../services/BrandServices";

type Props = {
  id: string;
};

export const BrandDetailScreen = ({ id }: Props) => {
  const brandData = useBrand(id);

  return (
    <CommonLayout>
      <QueryBoundary query={brandData}>{(brand) => <BrandDetail brand={brand} />}</QueryBoundary>
    </CommonLayout>
  );
};
