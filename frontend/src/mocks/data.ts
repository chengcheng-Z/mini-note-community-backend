import type {
  FeedTab,
  NoteDetail,
  NoteFeedItem,
  PublishNoteRequest,
  UserInfo,
} from "@/api/types";

const VIDEO_URIS = [
  "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
  "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
];

const NOTE_CARDS = [
  {
    cover: 6,
    title: "周末去山里走了走，空气好到不想回城",
    content: "路线不难走，来回大概三个小时。沿途有很多可以停下来休息的地方，记得带够水。",
  },
  {
    cover: 4,
    title: "老家的苹果熟了，摘了满满一篮",
    content: "今年的果子比去年甜，早上带着露水摘下来，洗干净就能直接吃。",
  },
  {
    cover: 8,
    title: "30 平小家的收纳改造",
    content: "先把不常用的东西收进柜子，常用的按使用频率放在伸手可及的位置。",
  },
  {
    cover: 3,
    title: "周末探店：这家轻食值得再来",
    content: "工作日人少，适合带电脑坐一下午。沙拉和烤蔬菜都不错，咖啡偏酸。",
  },
  {
    cover: 11,
    title: "这套通勤穿搭我穿了整整一周",
    content: "上衣选短款，下装高腰，颜色控制在三种以内，通勤和周末都能穿。",
  },
  {
    cover: 5,
    title: "周末带小狗去草地撒欢",
    content: "太阳不晒的时候出门，跑累了就趴在草地上不肯走，回家倒头就睡。",
  },
  {
    cover: 13,
    title: "城市夜景随手拍，氛围感拉满",
    content: "天黑之后找有反光的地面，画面会更有层次。手机专业模式把 ISO 调低一点。",
  },
  {
    cover: 2,
    title: "周末早午餐：松饼和水果",
    content: "面糊提前一晚拌好，第二天煎到两面金黄，淋一点蜂蜜就很好吃。",
  },
  {
    cover: 9,
    title: "夏天的早餐这样吃",
    content: "酸奶打底，铺上水果和坚果，五分钟就能端上桌，清爽又顶饱。",
  },
  {
    cover: 10,
    title: "第一次拍 vlog，记录普通的一天",
    content: "第一次拍没有想象中难，先把想说的话写下来，再分段拍，剪辑会轻松很多。",
  },
  {
    cover: 7,
    title: "周末去看了一套带院子的房子",
    content: "采光比想象中好，院子不大但够用。回来的路上一直在想怎么布置。",
  },
  {
    cover: 12,
    title: "秋天的第一件外套怎么选",
    content: "优先选版型，其次看面料，最后再考虑颜色。试穿时记得搭平时常穿的鞋。",
  },
  {
    cover: 14,
    title: "把阳台改成了小花园",
    content: "阳台朝南，光照够。选了几种好养的植物，浇水频率记在手机提醒里。",
  },
  {
    cover: 15,
    title: "一个人的晚间歌单",
    content: "戴上耳机，把房间的灯调暗，循环几首听了很多年的老歌。",
  },
  {
    cover: 1,
    title: "一个人的晚餐也要好好吃",
    content: "提前把菜备好，回家十分钟就能上桌。一个人吃饭也可以认真一点。",
  },
];

function coverImage(cover: number): string {
  return `/seed/cover-${cover}.jpg`;
}

function avatar(seed: number): string {
  return `/seed/avatar-${(seed % 5) + 1}.jpg`;
}

const ME: UserInfo = {
  id: 1,
  nickName: "小红薯",
  avatar: avatar(1),
  introduction: "这是演示账号，用来体验发布和点赞。",
};

const CREATORS: UserInfo[] = [
  {
    id: 2,
    nickName: "山野小鹿",
    avatar: avatar(2),
    introduction: "周末都在外面走走。",
  },
  {
    id: 3,
    nickName: "阿柚的厨房",
    avatar: avatar(3),
    introduction: "简单、好吃、不费时间。",
  },
  {
    id: 4,
    nickName: "一只桃子",
    avatar: avatar(4),
    introduction: "穿搭和日常。",
  },
  {
    id: 5,
    nickName: "慢半拍",
    avatar: avatar(5),
    introduction: "记录普通的一天。",
  },
];

type MockNote = NoteFeedItem & {
  content: string;
  imgUris: string[];
};

function buildNotes(): MockNote[] {
  return NOTE_CARDS.map((card, index) => {
    const creator = index % 7 === 6 ? ME : CREATORS[index % CREATORS.length];
    const type = index % 4 === 3 ? 1 : 0;
    const coverUrl = coverImage(card.cover);
    const imgUris =
      type === 0
        ? [
            coverUrl,
            coverImage(NOTE_CARDS[(index + 5) % NOTE_CARDS.length].cover),
            coverImage(NOTE_CARDS[(index + 10) % NOTE_CARDS.length].cover),
          ]
        : [];

    return {
      id: 1001 + index,
      type,
      title: card.title,
      cover: coverUrl,
      videoUri: type === 1 ? VIDEO_URIS[index % VIDEO_URIS.length] : undefined,
      videoKey: type === 1 ? `video/mock/note-${1001 + index}.mp4` : undefined,
      videoStatus: type === 1 ? 3 : undefined,
      videoCover: type === 1 ? coverUrl : undefined,
      videoDuration: type === 1 ? 18 + index : undefined,
      creator: {
        id: creator.id,
        nickName: creator.nickName,
        avatar: creator.avatar,
      },
      likeCount: 120 + index * 37,
      liked: false,
      createTime: new Date(Date.now() - index * 3_600_000).toISOString(),
      content: card.content,
      imgUris,
    };
  });
}

let notes: MockNote[] = buildNotes();
let following = new Set<number>();

export function resetMockData(): void {
  notes = buildNotes();
  following = new Set<number>();
}

export function getMe(): UserInfo {
  return { ...ME };
}

export function getUser(userId: number): UserInfo | null {
  if (userId === ME.id) {
    return getMe();
  }

  const creator = CREATORS.find((item) => item.id === userId);
  return creator ? { ...creator } : null;
}

function toFeedItem(note: MockNote): NoteFeedItem {
  return { ...note, creator: { ...note.creator } };
}

export function listFeed(
  pageNo: number,
  pageSize: number,
  tab: FeedTab,
  noteType?: 0 | 1,
): {
  items: NoteFeedItem[];
  pageNo: number;
  pageSize: number;
  totalCount: number;
  totalPage: number;
} {
  const safePageNo = Math.max(1, pageNo);
  const safePageSize = Math.max(1, pageSize);
  const tabFiltered =
    tab === "mine"
      ? notes.filter((note) => note.creator.id === ME.id)
      : tab === "follow"
        ? notes.filter((note) => note.creator.id !== ME.id)
        : notes;
  const filtered =
    noteType === undefined
      ? tabFiltered
      : tabFiltered.filter((note) => note.type === noteType);
  const start = (safePageNo - 1) * safePageSize;
  const items = filtered.slice(start, start + safePageSize).map(toFeedItem);

  return {
    items,
    pageNo: safePageNo,
    pageSize: safePageSize,
    totalCount: filtered.length,
    totalPage: Math.ceil(filtered.length / safePageSize),
  };
}

export function getNoteDetail(noteId: number): NoteDetail | null {
  const note = notes.find((item) => item.id === noteId);

  if (!note) {
    return null;
  }

  const creator = getUser(note.creator.id);

  return {
    id: note.id,
    type: note.type,
    title: note.title,
    content: note.content,
    imgUris: [...note.imgUris],
    videoUri: note.videoUri,
    videoKey: note.videoKey,
    videoStatus: note.videoStatus,
    videoCover: note.videoCover,
    videoDuration: note.videoDuration,
    creatorId: note.creator.id,
    creatorName: creator?.nickName ?? note.creator.nickName,
    avatar: note.creator.avatar,
    updateTime: note.createTime,
    visible: 0,
    likeCount: note.likeCount,
    liked: note.liked,
    following: following.has(note.creator.id),
    topicName: undefined,
    topicId: undefined,
  };
}

export function setLiked(noteId: number, liked: boolean): boolean {
  const note = notes.find((item) => item.id === noteId);

  if (!note || note.liked === liked) {
    return false;
  }

  note.liked = liked;
  note.likeCount = Math.max(0, note.likeCount + (liked ? 1 : -1));
  return true;
}

export function getLikedStatus(noteIds: number[]): Record<string, boolean> {
  return Object.fromEntries(
    noteIds.map((noteId) => [
      String(noteId),
      notes.find((note) => note.id === noteId)?.liked ?? false,
    ]),
  );
}

export function setFollowing(userId: number, followed: boolean): boolean {
  if (userId === ME.id) {
    return false;
  }

  if (followed) {
    following.add(userId);
  } else {
    following.delete(userId);
  }

  return true;
}

export function isFollowing(userId: number): boolean {
  return following.has(userId);
}

export function publishNote(payload: PublishNoteRequest): number {
  const id = Math.max(...notes.map((note) => note.id), 1000) + 1;
  const cover =
    payload.imgUris?.[0] ?? coverImage((id % NOTE_CARDS.length) + 1);
  const note: MockNote = {
    id,
    type: payload.type,
    title: payload.title?.trim() || "未命名笔记",
    cover,
    videoUri:
      payload.videoUri ?? (payload.videoKey ? VIDEO_URIS[0] : undefined),
    videoKey: payload.videoKey,
    videoStatus: payload.type === 1 ? 3 : undefined,
    videoCover: payload.type === 1 ? cover : undefined,
    videoDuration: payload.type === 1 ? 20 : undefined,
    creator: {
      id: ME.id,
      nickName: ME.nickName,
      avatar: ME.avatar,
    },
    likeCount: 0,
    liked: false,
    createTime: new Date().toISOString(),
    content: payload.content ?? "",
    imgUris: payload.imgUris ?? [],
  };

  notes = [note, ...notes];
  return id;
}

export function listFollowing(pageNo: number, pageSize: number) {
  const users = CREATORS.filter((creator) => following.has(creator.id)).map(
    (creator) => ({
      userId: creator.id,
      avatar: creator.avatar,
      nickname: creator.nickName,
      introduction: creator.introduction,
    }),
  );
  const start = (Math.max(1, pageNo) - 1) * pageSize;

  return {
    items: users.slice(start, start + pageSize),
    pageNo,
    pageSize,
    totalCount: users.length,
    totalPage: Math.ceil(users.length / pageSize),
  };
}

export function listFans(pageNo: number, pageSize: number) {
  const users = CREATORS.slice(0, 3).map((creator) => ({
    userId: creator.id,
    avatar: creator.avatar,
    nickname: creator.nickName,
    introduction: creator.introduction,
    fansTotal: 120,
    noteTotal: 18,
  }));
  const start = (Math.max(1, pageNo) - 1) * pageSize;

  return {
    items: users.slice(start, start + pageSize),
    pageNo,
    pageSize,
    totalCount: users.length,
    totalPage: Math.ceil(users.length / pageSize),
  };
}
