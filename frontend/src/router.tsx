import { Route, Routes } from "react-router-dom";
import RequireAuth from "@/auth/RequireAuth";
import Layout from "@/components/Layout";
import {
  HomePage,
  LoginPage,
  MessagesPage,
  NoteDetailPage,
  NotFoundPage,
  ProfilePage,
  PublishPage,
} from "@/routes/pages";

export default function AppRoutes() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route element={<Layout />}>
        <Route path="/" element={<HomePage />} />
        <Route path="/note/:id" element={<NoteDetailPage />} />
        <Route
          path="/messages"
          element={
            <RequireAuth>
              <MessagesPage />
            </RequireAuth>
          }
        />
        <Route
          path="/publish"
          element={
            <RequireAuth>
              <PublishPage />
            </RequireAuth>
          }
        />
        <Route
          path="/profile"
          element={
            <RequireAuth>
              <ProfilePage />
            </RequireAuth>
          }
        />
      </Route>
      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  );
}
