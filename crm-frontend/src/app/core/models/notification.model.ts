export interface CrmNotification {
  id: number;
  title: string;
  message: string;
  type: string;
  isRead: boolean;
  createdAt: string;
  entityType?: string | null;
  entityId?: number | null;
  readAt?: string | null;
}

export interface UnreadCount {
  unreadCount: number;
}
