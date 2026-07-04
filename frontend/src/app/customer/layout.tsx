import { AppShell } from "@/components/AppShell";
import { RoleGuard } from "@/components/RoleGuard";

const NAV_LINKS = [
  { href: "/customer", label: "My claims" },
  { href: "/customer/claims/new", label: "Submit a claim" },
];

export default function CustomerLayout({ children }: { children: React.ReactNode }) {
  return (
    <RoleGuard allow={["CUSTOMER"]}>
      <AppShell navLinks={NAV_LINKS}>{children}</AppShell>
    </RoleGuard>
  );
}
