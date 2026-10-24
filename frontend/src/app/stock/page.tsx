import StockDelDia from "@/components/organisms/StockDelDia";
import PlantillaPanel from "@/components/templates/PlantillaPanel";

export const metadata = {
  title: "Stock de hoy - Pipo",
};

export default function Stock() {
  return (
    <PlantillaPanel>
      <StockDelDia />
    </PlantillaPanel>
  );
}
