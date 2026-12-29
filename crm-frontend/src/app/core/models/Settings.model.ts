export interface CompanySettings {
  id?: number;
  companyName: string;
  legalName?: string | null;
  defaultCurrency: string;
  defaultTimezone: string;
  dateFormat: string;
  fiscalYearStartMonth: number;
  supportEmail?: string | null;
  adminNotificationEmail?: string | null;
  websiteUrl?: string | null;
  updatedById?: number | null;
  updatedByName?: string | null;
  updatedAt?: string;
}

export interface SecurityPolicy {
  id?: number;
  minPasswordLength: number;
  passwordExpiryDays: number;
  requireUppercase: boolean;
  requireLowercase: boolean;
  requireNumber: boolean;
  requireSpecialChar: boolean;
  maxFailedLoginAttempts: number;
  lockoutDurationMinutes: number;
  sessionTimeoutMinutes: number;
  enforceTwoFactor: boolean;
  ipAllowlistEnabled: boolean;
  allowedIpRanges?: string | null;
  updatedById?: number | null;
  updatedByName?: string | null;
  updatedAt?: string;
}

export interface SystemBackupResponse {
  id: number;
  snapshotName: string;
  triggerType: 'MANUAL' | 'SCHEDULED';
  status: 'IN_PROGRESS' | 'COMPLETED' | 'FAILED';
  storageLocation?: string | null;
  sizeBytes: number;
  notes?: string | null;
  completedAt?: string | null;
  triggeredById?: number | null;
  triggeredByName?: string | null;
  createdAt: string;
}
