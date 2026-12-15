import { Routes, Route, Navigate, Outlet } from 'react-router-dom';
import { useAuthStore } from '@/features/auth/authStore';
import { Layout } from '@/widgets/Layout';
import { LoginPage } from '@/pages/LoginPage';
import { RegisterPage } from '@/pages/RegisterPage';
import { DashboardPage } from '@/pages/DashboardPage';
import { AssignmentsPage } from '@/pages/AssignmentsPage';
import { AssignmentDetailPage } from '@/pages/AssignmentDetailPage';
import { QuestsPage } from '@/pages/QuestsPage';
import { LeaderboardPage } from '@/pages/LeaderboardPage';
import { ProfilePage } from '@/pages/ProfilePage';
import { InstructorPage } from '@/pages/InstructorPage';
import { AdminPage } from '@/pages/AdminPage';

function homeFor(role?: 'STUDENT' | 'INSTRUCTOR' | 'ADMIN' | null): string {
  if (role === 'INSTRUCTOR') return '/instructor';
  if (role === 'ADMIN') return '/admin';
  return '/dashboard';
}

function ProtectedRoute({ children, allowedRoles }: { children: React.ReactNode; allowedRoles?: ('STUDENT' | 'INSTRUCTOR' | 'ADMIN')[] }) {
  const { isAuthenticated, isLoading, user } = useAuthStore();

  if (isLoading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-background">
        <div className="animate-spin rounded-full h-8 w-8 border-2 border-accent-xp border-t-transparent" />
      </div>
    );
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  if (allowedRoles && user && !allowedRoles.includes(user.role)) {
    return <Navigate to={homeFor(user.role)} replace />;
  }

  return <>{children}</>;
}

function PublicRoute({ children }: { children: React.ReactNode }) {
  const { isAuthenticated, isLoading, user } = useAuthStore();

  if (isLoading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-background">
        <div className="animate-spin rounded-full h-8 w-8 border-2 border-accent-xp border-t-transparent" />
      </div>
    );
  }

  if (isAuthenticated) {
    return <Navigate to={homeFor(user?.role)} replace />;
  }

  return <>{children}</>;
}

function PrivateLayout() {
  return (
    <Layout>
      <ProtectedRoute allowedRoles={['STUDENT', 'INSTRUCTOR']}>
        <Outlet />
      </ProtectedRoute>
    </Layout>
  );
}

function StudentLayout() {
  return (
    <Layout>
      <ProtectedRoute allowedRoles={['STUDENT']}>
        <Outlet />
      </ProtectedRoute>
    </Layout>
  );
}

function InstructorLayout() {
  return (
    <Layout>
      <ProtectedRoute allowedRoles={['INSTRUCTOR']}>
        <Outlet />
      </ProtectedRoute>
    </Layout>
  );
}

function AdminLayout() {
  return (
    <Layout>
      <ProtectedRoute allowedRoles={['ADMIN']}>
        <Outlet />
      </ProtectedRoute>
    </Layout>
  );
}

export function AppRouter() {
  return (
    <Routes>
      <Route path="/login" element={<PublicRoute><LoginPage /></PublicRoute>} />
      <Route path="/register" element={<PublicRoute><RegisterPage /></PublicRoute>} />

      <Route element={<PrivateLayout />}>
        <Route path="/dashboard" element={<DashboardPage />} />
        <Route path="/assignments" element={<AssignmentsPage />} />
        <Route path="/assignments/:id" element={<AssignmentDetailPage />} />
        <Route path="/quests" element={<QuestsPage />} />
        <Route path="/leaderboard" element={<LeaderboardPage />} />
      </Route>

      <Route element={<StudentLayout />}>
        <Route path="/profile" element={<ProfilePage />} />
      </Route>

      <Route element={<InstructorLayout />}>
        <Route path="/instructor" element={<InstructorPage />} />
      </Route>

      <Route element={<AdminLayout />}>
        <Route path="/admin" element={<AdminPage />} />
      </Route>

      <Route path="*" element={<Navigate to="/dashboard" replace />} />
    </Routes>
  );
}