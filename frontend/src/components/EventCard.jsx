import { useState } from 'react';
import { apiClient } from '../api/apiClient';
import { useAuth } from '../context/AuthContext';

export default function EventCard({ event, onBooked, onRequireAuth }) {
  const { isAuthenticated } = useAuth();
  const [tickets, setTickets] = useState(1);
  const [submitting, setSubmitting] = useState(false);
  const [feedback, setFeedback] = useState(null);

  const isSoldOut = event.seatsAvailable <= 0;
  const hasStarted = new Date(event.eventDateTime) <= new Date();
  const isDisabled = isSoldOut || hasStarted || submitting;

  const formattedDate = new Date(event.eventDateTime).toLocaleString(undefined, {
    dateStyle: 'medium',
    timeStyle: 'short',
  });

  const handleBook = async () => {
    if (!isAuthenticated) {
      onRequireAuth();
      return;
    }
    setFeedback(null);
    setSubmitting(true);
    try {
      const booking = await apiClient.bookTickets(event.id, tickets);
      setFeedback({
        type: 'success',
        text: `Booked ${booking.tickets} ticket(s) for ₹${Number(booking.totalPrice).toFixed(2)}!`,
      });
      setTickets(1);
      onBooked();
    } catch (err) {
      setFeedback({ type: 'error', text: err.message });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="bg-white rounded-xl border border-slate-200 shadow-xs hover:shadow-md transition flex flex-col justify-between p-5">
      <div>
        <div className="flex items-center justify-between gap-2 mb-2">
          <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold uppercase tracking-wide bg-indigo-50 text-indigo-700">
            {event.category}
          </span>
          <span className="text-xs font-mono text-slate-500">{event.eventCode}</span>
        </div>

        <h3 className="text-lg font-bold text-slate-900 line-clamp-1">{event.name}</h3>
        <p className="text-sm text-slate-600 mt-1">{event.venue}</p>
        <p className="text-xs text-slate-500 mt-1">{formattedDate}</p>

        <div className="mt-4 pt-4 border-t border-slate-100 flex items-center justify-between">
          <div>
            <span className="text-xs text-slate-500 block">Ticket Price</span>
            <span className="text-lg font-bold text-slate-900">
              ₹{Number(event.ticketPrice).toFixed(2)}
            </span>
          </div>

          <div className="text-right">
            <span className="text-xs text-slate-500 block">Availability</span>
            {hasStarted ? (
              <span className="inline-block px-2 py-0.5 rounded text-xs font-semibold bg-slate-100 text-slate-600">
                Event Started
              </span>
            ) : isSoldOut ? (
              <span className="inline-block px-2 py-0.5 rounded text-xs font-semibold bg-red-100 text-red-700">
                Sold Out
              </span>
            ) : (
              <span className="inline-block px-2 py-0.5 rounded text-xs font-semibold bg-emerald-50 text-emerald-700">
                {event.seatsAvailable} seats left
              </span>
            )}
          </div>
        </div>
      </div>

      <div className="mt-5">
        {feedback && (
          <div
            className={`mb-3 p-2.5 rounded-lg text-xs font-medium ${
              feedback.type === 'success'
                ? 'bg-emerald-50 text-emerald-800 border border-emerald-200'
                : 'bg-red-50 text-red-700 border border-red-200'
            }`}
          >
            {feedback.text}
          </div>
        )}

        <div className="flex items-center gap-2">
          <input
            type="number"
            min={1}
            max={Math.max(1, event.seatsAvailable)}
            disabled={isDisabled}
            value={tickets}
            onChange={(e) => setTickets(Math.max(1, parseInt(e.target.value, 10) || 1))}
            aria-label="Number of tickets"
            className="w-20 rounded-lg border border-slate-300 px-3 py-2 text-sm text-center font-medium disabled:bg-slate-100 disabled:text-slate-400"
          />
          <button
            type="button"
            disabled={isDisabled}
            onClick={handleBook}
            className="flex-1 py-2 px-4 rounded-lg text-sm font-semibold text-white bg-indigo-600 hover:bg-indigo-500 disabled:bg-slate-300 disabled:cursor-not-allowed transition cursor-pointer"
          >
            {hasStarted
              ? 'Started'
              : isSoldOut
              ? 'Sold Out'
              : submitting
              ? 'Booking...'
              : 'Book Tickets'}
          </button>
        </div>
      </div>
    </div>
  );
}