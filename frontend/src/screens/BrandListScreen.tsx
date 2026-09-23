import { BrandList } from "@/components/BrandList/BrandList";
import { QueryBoundary } from "@/components/QueryBoundary/QueryBoundary";
import { useBrandList } from "@/services/BrandServices";

import { CommonLayout } from "../components/CommonLayout/CommonLayout";

export const BrandListScreen = () => {
  const brandData = useBrandList();

  return (
    <CommonLayout>
      <QueryBoundary query={brandData}>{(brands) => <BrandList brands={brands} />}</QueryBoundary>
    </CommonLayout>
  );
};
