const API_BASE_URL = 'http://localhost:8080/api';

async function request(endpoint, options = {}) {
  const token = localStorage.getItem('token');
  const headers = {
    'Content-Type': 'application/json',
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
    ...options.headers,
  };

  const response = await fetch(`${API_BASE_URL}${endpoint}`, {
    ...options,
    headers,
  });

  if (response.status === 204) {
    return null;
  }

  const text = await response.text();
  const data = text ? JSON.parse(text) : null;

  if (!response.ok) {
    if (response.status === 401 && !endpoint.startsWith('/auth/')) {
      localStorage.removeItem('token');
      localStorage.removeItem('user');
      window.dispatchEvent(new Event('auth:expired'));
    }
    const validationMsg = data?.validationErrors
      ? Object.values(data.validationErrors).join(', ')
      : null;
    throw new Error(validationMsg || data?.message || `Request failed (${response.status})`);
  }

  return data;
}

export const apiClient = {
  register: (payload) =>
    request('/auth/register', { method: 'POST', body: JSON.stringify(payload) }),

  login: (payload) =>
    request('/auth/login', { method: 'POST', body: JSON.stringify(payload) }),

  getUpcomingEvents: () => request('/events'),

  searchEvents: (filters) => {
    const params = new URLSearchParams();
    Object.entries(filters).forEach(([key, value]) => {
      if (value !== '' && value !== null && value !== undefined) {
        params.append(key, value);
      }
    });
    const queryString = params.toString();
    return request(queryString ? `/events/search?${queryString}` : '/events');
  },

  createEvent: (payload) =>
    request('/events', { method: 'POST', body: JSON.stringify(payload) }),

  updateEvent: (id, payload) =>
    request(`/events/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),

  deleteEvent: (id) =>
    request(`/events/${id}`, { method: 'DELETE' }),

  addSeats: (id, seats) =>
    request(`/events/${id}/add-seats`, {
      method: 'POST',
      body: JSON.stringify({ seats: Number(seats) }),
    }),

  bookTickets: (eventId, tickets) =>
    request(`/events/${eventId}/book`, {
      method: 'POST',
      body: JSON.stringify({ tickets: Number(tickets) }),
    }),

  getMyBookings: () => request('/bookings/me'),

  cancelBooking: (bookingId) =>
    request(`/bookings/${bookingId}/cancel`, { method: 'POST' }),
};