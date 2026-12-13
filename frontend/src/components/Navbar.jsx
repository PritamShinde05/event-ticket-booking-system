import { useAuth } from '../context/AuthContext';

export default function Navbar({ activeTab, setActiveTab, onOpenAuth }) {
  const { user, isAuthenticated, isAdmin, logout } = useAuth();

  return (
    <header className="bg-slate-900 text-white shadow-md sticky top-0 z-30">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between">
        <div className="flex items-center gap-6">
          <button
            type="button"
            onClick={() => setActiveTab('events')}
            className="text-lg font-bold tracking-tight text-indigo-400 hover:text-indigo-300 cursor-pointer"
          >
            TicketPulse
          </button>

          <nav className="flex items-center gap-2 sm:gap-4">
            <button
              type="button"
              onClick={() => setActiveTab('events')}
              className={`px-3 py-1.5 rounded-md text-sm font-medium transition cursor-pointer ${
                activeTab === 'events'
                  ? 'bg-indigo-600 text-white'
                  : 'text-slate-300 hover:bg-slate-800 hover:text-white'
              }`}
            >
              Upcoming Events
            </button>

            {isAuthenticated && (
              <button
                type="button"
                onClick={() => setActiveTab('bookings')}
                className={`px-3 py-1.5 rounded-md text-sm font-medium transition cursor-pointer ${
                  activeTab === 'bookings'
                    ? 'bg-indigo-600 text-white'
                    : 'text-slate-300 hover:bg-slate-800 hover:text-white'
                }`}
              >
                My Bookings
              </button>
            )}

            {isAdmin && (
              <button
                type="button"
                onClick={() => setActiveTab('admin')}
                className={`px-3 py-1.5 rounded-md text-sm font-medium transition cursor-pointer ${
                  activeTab === 'admin'
                    ? 'bg-amber-600 text-white'
                    : 'text-amber-300 hover:bg-slate-800 hover:text-amber-200'
                }`}
              >
                Admin Panel
              </button>
            )}
          </nav>
        </div>

        <div className="flex items-center gap-3">
          {isAuthenticated ? (
            <>
              <div className="hidden sm:flex flex-col text-right">
                <span className="text-sm font-medium text-white">{user.name}</span>
                <span className="text-xs text-slate-400">{user.role}</span>
              </div>
              <button
                type="button"
                onClick={() => {
                  logout();
                  setActiveTab('events');
                }}
                className="px-3.5 py-1.5 rounded-md text-sm font-medium bg-slate-800 hover:bg-slate-700 text-slate-200 border border-slate-700 cursor-pointer"
              >
                Logout
              </button>
            </>
          ) : (
            <button
              type="button"
              onClick={onOpenAuth}
              className="px-4 py-1.5 rounded-md text-sm font-semibold bg-indigo-600 hover:bg-indigo-500 text-white shadow-sm cursor-pointer"
            >
              Sign In / Register
            </button>
          )}
        </div>
      </div>
    </header>
  );
}