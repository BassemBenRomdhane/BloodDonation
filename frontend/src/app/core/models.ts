export type Role = 'ADMIN' | 'HOSPITAL_STAFF' | 'DONOR';

export interface Session { token: string; role: Role; fullName: string; userId?: number; [k: string]: unknown }

export interface ApiError { message: string; fields: Record<string, string>; status: number }

export interface Page<T> { content: T[]; page: number; size: number; totalElements: number; totalPages: number }

export interface Hospital {
  id: number; name: string; address: string; latitude: number; longitude: number; phone: string; status: string;
  ownerName?: string; ownerEmail?: string;
}

export interface BloodRequest {
  id: number; bloodGroup: string; bloodGroupLabel: string; unitsNeeded: number; urgency: string; status: string;
  neededBy: string; createdAt: string; notes?: string | null; expired?: boolean;
  cancelledByAdmin?: boolean; cancelReason?: string;
  hospitalName?: string; hospitalAddress?: string;
}

export interface HospitalOffer {
  id: number; requestId: number; status: 'PENDING' | 'ACCEPTED' | 'DECLINED' | string;
  donorName: string | null; donorPhone: string | null; donorLatitude: number | null; donorLongitude: number | null;
  distanceKm: number | null; createdAt: string; respondedAt: string | null; donationConfirmed: boolean;
}

export interface AdminUser { id: number; fullName: string; email: string; role: Role; status: string }

export interface AuditRow { id: number; createdAt: string; actorName: string; action: string; details: string }

export interface TimelinePoint { date: string; published: number; fulfilled: number; cancelled: number }
