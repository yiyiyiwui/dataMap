import http from './request';

export interface HistoryEvent {
  id?: number;
  regionAdcode?: string;
  year?: number;
  title: string;
  summary?: string;
  sortOrder?: number;
}

export async function fetchEvents(region?: string): Promise<HistoryEvent[]> {
  return await http.get('/api/history/events', { params: { region } });
}

export async function saveEvent(e: HistoryEvent): Promise<any> {
  return await http.post('/api/admin/history/event', e);
}

export async function deleteEvent(id: number): Promise<any> {
  return await http.delete('/api/admin/history/event/' + id);
}
