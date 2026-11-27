import { useQuery } from "@tanstack/react-query";
import { fetchFeed } from "@/api/notes";
import { fetchFansList, fetchFollowingList } from "@/api/relations";

export function useProfileStats(userId: number) {
  return useQuery({
    queryKey: ["profileStats", userId],
    queryFn: async () => {
      const [notes, following, fans] = await Promise.all([
        fetchFeed({ pageNo: 1, pageSize: 1, tab: "mine" }),
        fetchFollowingList(userId, 1),
        fetchFansList(userId, 1),
      ]);

      return {
        notes: notes.totalCount,
        following: following.totalCount,
        fans: fans.totalCount,
      };
    },
    enabled: userId > 0,
  });
}
