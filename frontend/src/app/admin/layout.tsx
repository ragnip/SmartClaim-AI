import { AppShell } from "@/components/AppShell";
import { RoleGuard } from "@/components/RoleGuard";

const NAV_LINKS = [
  { href: "/admin", label: "Users" },
  { href: "/admin/categories", label: "Claim categories" },
  { href: "/admin/review-rules", label: "Review rules" },
];

export default function AdminLayout({ children }: { children: React.ReactNode }) {
  return (
    <RoleGuard allow={["ADMIN"]}>
      <AppShell navLinks={NAV_LINKS}>{children}</AppShell>
    </RoleGuard>
  );
}
