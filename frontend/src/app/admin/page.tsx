"use client";

import { useEffect, useState } from "react";
import { Button } from "@/components/Button";
import { Card } from "@/components/Card";
import { ApiRequestError, api } from "@/lib/api";
import type { Role, UserResponse } from "@/lib/types";

const ALL_ROLES: Role[] = ["CUSTOMER", "CLAIMS_ANALYST", "MANAGER", "ADMIN"];

function UserRow({ user, onSaved }: { user: UserResponse; onSaved: (updated: UserResponse) => void }) {
  const [roles, setRoles] = useState<Role[]>(user.roles);
  const [isSaving, setIsSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  function toggleRole(role: Role) {
    setRoles((prev) => (prev.includes(role) ? prev.filter((r) => r !== role) : [...prev, role]));
  }

  async function handleSave() {
    setIsSaving(true);
    setError(null);
    try {
      const updated = await api.patch<UserResponse>(`/api/users/${user.id}/roles`, { roles });
      onSaved(updated);
    } catch (err) {
      setError(err instanceof ApiRequestError ? err.message : "Could not update roles.");
    } finally {
      setIsSaving(false);
    }
  }

  const isDirty = JSON.stringify([...roles].sort()) !== JSON.stringify([...user.roles].sort());

  return (
    <tr className="border-b border-slate-100 last:border-0 dark:border-slate-800">
      <td className="px-4 py-3">
        <p className="font-medium text-slate-900 dark:text-slate-100">{user.fullName}</p>
        <p className="text-xs text-slate-500 dark:text-slate-400">{user.email}</p>
      </td>
      <td className="px-4 py-3">
        <div className="flex flex-wrap gap-3">
          {ALL_ROLES.map((role) => (
            <label key={role} className="flex items-center gap-1.5 text-xs text-slate-600 dark:text-slate-300">
              <input type="checkbox" checked={roles.includes(role)} onChange={() => toggleRole(role)} />
              {role.replaceAll("_", " ")}
            </label>
          ))}
        </div>
        {error && <p className="mt-1 text-xs text-red-600 dark:text-red-400">{error}</p>}
      </td>
      <td className="px-4 py-3 text-right">
        <Button variant="secondary" disabled={!isDirty || isSaving} onClick={handleSave}>
          {isSaving ? "Saving..." : "Save"}
        </Button>
      </td>
    </tr>
  );
}

export default function AdminUsersPage() {
  const [users, setUsers] = useState<UserResponse[] | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api
      .get<UserResponse[]>("/api/users")
      .then(setUsers)
      .catch(() => setError("Could not load users."));
  }, []);

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-semibold text-slate-900 dark:text-slate-50">Users</h1>
      {error && <p className="text-sm text-red-600 dark:text-red-400">{error}</p>}
      {users && (
        <Card className="overflow-x-auto p-0">
          <table className="w-full text-sm">
            <thead className="border-b border-slate-200 text-left text-slate-500 dark:border-slate-700 dark:text-slate-400">
              <tr>
                <th className="px-4 py-3 font-medium">User</th>
                <th className="px-4 py-3 font-medium">Roles</th>
                <th className="px-4 py-3" />
              </tr>
            </thead>
            <tbody>
              {users.map((user) => (
                <UserRow
                  key={user.id}
                  user={user}
                  onSaved={(updated) => setUsers((prev) => prev!.map((u) => (u.id === updated.id ? updated : u)))}
                />
              ))}
            </tbody>
          </table>
        </Card>
      )}
    </div>
  );
}
