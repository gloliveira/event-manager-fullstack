export interface Event {
  id: number;
  title: string;
  description?: string | null;
  eventDateTime: string;
  location: string;
  createdAt: string;
  updatedAt: string;
}

export interface EventRequest {
  title: string;
  description?: string | null;
  eventDateTime: string;
  location: string;
}
