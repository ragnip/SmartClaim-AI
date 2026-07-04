import { AppShell } from "@/components/AppShell";
import { RoleGuard } from "@/components/RoleGuard";

const NAV_LINKS = [{ href: "/analyst", label: "Claims queue" }];

export default function AnalystLayout({ children }: { children: React.ReactNode }) {
  return (
    <RoleGuard allow={["CLAIMS_ANALYST"]}>
      <AppShell navLinks={NAV_LINKS}>{children}</AppShell>
    </RoleGuard>
  );
}
