export interface Player {
  id: number;
  username: string;
  email: string;
  createdAt: string;
  avatar?: string | null;
  externalUserId?: string | null;
}

export interface CreatePlayerRequest {
  username: string;
  email: string;
  externalUserId?: string;
}
