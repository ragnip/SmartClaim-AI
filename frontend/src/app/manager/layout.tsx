import { AppShell } from "@/components/AppShell";
import { RoleGuard } from "@/components/RoleGuard";

const NAV_LINKS = [{ href: "/manager", label: "Dashboard" }];

export default function ManagerLayout({ children }: { children: React.ReactNode }) {
  return (
    <RoleGuard allow={["MANAGER"]}>
      <AppShell navLinks={NAV_LINKS}>{children}</AppShell>
    </RoleGuard>
  );
}
