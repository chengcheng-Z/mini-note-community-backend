import { lazy } from "react";

export const pageLoaders = {
  home: () => import("@/pages/HomePage"),
  login: () => import("@/pages/LoginPage"),
  noteDetail: () => import("@/pages/NoteDetailPage"),
  messages: () => import("@/pages/MessagesPage"),
  publish: () => import("@/pages/PublishPage"),
  profile: () => import("@/pages/ProfilePage"),
  notFound: () => import("@/pages/NotFoundPage"),
};

export const HomePage = lazy(pageLoaders.home);
export const LoginPage = lazy(pageLoaders.login);
export const NoteDetailPage = lazy(pageLoaders.noteDetail);
export const MessagesPage = lazy(pageLoaders.messages);
export const PublishPage = lazy(pageLoaders.publish);
export const ProfilePage = lazy(pageLoaders.profile);
export const NotFoundPage = lazy(pageLoaders.notFound);
