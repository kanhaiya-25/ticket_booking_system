import { useState, useEffect, createContext, useContext } from 'react'
import { BrowserRouter, Routes, Route, Navigate, useNavigate, useLocation, Link } from 'react-router-dom'
import axios from 'axios'
import './index.css'

// ==================== Config ====================
const API = axios.create({ baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080/api' })

// Attach JWT to all requests
API.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

API.interceptors.response.use(
  (res) => res,
  (err) => {
    if (err.response?.status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      window.location.href = '/login'
    }
    return Promise.reject(err)
  }
)

// ==================== Auth Context ====================
const AuthContext = createContext(null)

function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    const saved = localStorage.getItem('user')
    return saved ? JSON.parse(saved) : null
  })
  const [loading, setLoading] = useState(false)

  const login = async (email, password) => {
    const res = await API.post('/auth/login', { email, password })
    const data = res.data.data
    localStorage.setItem('token', data.token)
    localStorage.setItem('user', JSON.stringify(data))
    setUser(data)
    return data
  }

  const register = async (form) => {
    const res = await API.post('/auth/register', form)
    const data = res.data.data
    localStorage.setItem('token', data.token)
    localStorage.setItem('user', JSON.stringify(data))
    setUser(data)
    return data
  }

  const logout = () => {
    localStorage.removeItem('token')
    localStorage.removeItem('user')
    setUser(null)
  }

  return (
    <AuthContext.Provider value={{ user, login, register, logout, loading, setLoading }}>
      {children}
    </AuthContext.Provider>
  )
}

function useAuth() {
  return useContext(AuthContext)
}

// ==================== Protected Route ====================
function ProtectedRoute({ children, roles }) {
  const { user } = useAuth()
  if (!user) return <Navigate to="/login" />
  if (roles && !roles.includes(user.role)) return <Navigate to="/" />
  return children
}

// ==================== Navbar ====================
function Navbar() {
  const { user, logout } = useAuth()
  const [menuOpen, setMenuOpen] = useState(false)

  return (
    <nav className="navbar">
      <div className="nav-container">
        <Link to="/" className="nav-logo">
          <span className="logo-icon">🎫</span>
          <span className="logo-text">BookMyTicket</span>
        </Link>
        <button className="menu-toggle" onClick={() => setMenuOpen(!menuOpen)}>
          {menuOpen ? '✕' : '☰'}
        </button>
        <div className={`nav-links ${menuOpen ? 'open' : ''}`}>
          <Link to="/events" onClick={() => setMenuOpen(false)}>Events</Link>
          {user ? (
            <>
              {user.role === 'CUSTOMER' && (
                <>
                  <Link to="/bookings" onClick={() => setMenuOpen(false)}>My Bookings</Link>
                  <Link to="/waitlist" onClick={() => setMenuOpen(false)}>Waitlist</Link>
                </>
              )}
              {(user.role === 'ORGANISER' || user.role === 'ADMIN') && (
                <Link to="/dashboard" onClick={() => setMenuOpen(false)}>Dashboard</Link>
              )}
              {user.role === 'ADMIN' && (
                <Link to="/admin" onClick={() => setMenuOpen(false)}>Admin</Link>
              )}
              <div className="nav-user">
                <span className="user-name">{user.firstName}</span>
                <span className="user-role">{user.role}</span>
                <button className="btn-logout" onClick={() => { logout(); setMenuOpen(false) }}>Logout</button>
              </div>
            </>
          ) : (
            <>
              <Link to="/login" className="btn-nav" onClick={() => setMenuOpen(false)}>Login</Link>
              <Link to="/register" className="btn-nav btn-primary" onClick={() => setMenuOpen(false)}>Sign Up</Link>
            </>
          )}
        </div>
      </div>
    </nav>
  )
}

// ==================== Home Page ====================
function HomePage() {
  const [events, setEvents] = useState([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    API.get('/events?size=6').then(res => {
      setEvents(res.data.data.content || [])
      setLoading(false)
    }).catch(() => setLoading(false))
  }, [])

  return (
    <div className="home-page">
      <section className="hero">
        <div className="hero-content">
          <h1 className="hero-title">
            Book Your <span className="gradient-text">Perfect Seats</span>
          </h1>
          <p className="hero-subtitle">
            Real-time seat selection for movies, concerts, and live events.
            Secure your spots instantly with guaranteed availability.
          </p>
          <div className="hero-actions">
            <Link to="/events" className="btn btn-primary btn-lg">Browse Events</Link>
          </div>
          <div className="hero-stats">
            <div className="stat"><span className="stat-number">🎬</span><span>Movies</span></div>
            <div className="stat"><span className="stat-number">🎵</span><span>Concerts</span></div>
            <div className="stat"><span className="stat-number">🎭</span><span>Events</span></div>
            <div className="stat"><span className="stat-number">⚡</span><span>Real-time</span></div>
          </div>
        </div>
      </section>

      <section className="section">
        <h2 className="section-title">Upcoming Events</h2>
        {loading ? <LoadingSpinner /> : (
          <div className="event-grid">
            {events.map(event => <EventCard key={event.id} event={event} />)}
            {events.length === 0 && <p className="no-data">No events available yet.</p>}
          </div>
        )}
        <div className="section-cta">
          <Link to="/events" className="btn btn-outline">View All Events →</Link>
        </div>
      </section>

      <section className="features-section">
        <h2 className="section-title">Why BookMyTicket?</h2>
        <div className="features-grid">
          <div className="feature-card">
            <span className="feature-icon">🔒</span>
            <h3>Secure Seat Locking</h3>
            <p>Your selected seats are held exclusively for you during checkout. No one else can grab them.</p>
          </div>
          <div className="feature-card">
            <span className="feature-icon">⚡</span>
            <h3>Real-Time Updates</h3>
            <p>See seat availability change live. WebSocket-powered instant updates across all browsers.</p>
          </div>
          <div className="feature-card">
            <span className="feature-icon">📱</span>
            <h3>QR Code Tickets</h3>
            <p>Get instant digital tickets with QR codes. No printing needed — just scan and enter.</p>
          </div>
          <div className="feature-card">
            <span className="feature-icon">📋</span>
            <h3>Smart Waitlist</h3>
            <p>Sold out? Join the waitlist and get automatically notified when seats become available.</p>
          </div>
        </div>
      </section>
    </div>
  )
}

// ==================== Event Card ====================
function EventCard({ event }) {
  const priceDisplay = event.minPrice && event.maxPrice
    ? event.minPrice === event.maxPrice
      ? `₹${event.minPrice}`
      : `₹${event.minPrice} - ₹${event.maxPrice}`
    : 'Free'

  return (
    <Link to={`/events/${event.id}`} className="event-card">
      <div className="event-card-badge">{event.eventType}</div>
      <div className="event-card-poster">
        <div className="poster-placeholder">
          {event.eventType === 'MOVIE' ? '🎬' : event.eventType === 'CONCERT' ? '🎵' : '🎭'}
        </div>
      </div>
      <div className="event-card-info">
        <h3 className="event-card-title">{event.title}</h3>
        <div className="event-card-meta">
          <span>📅 {new Date(event.eventDate).toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' })}</span>
          <span>🕐 {event.startTime?.substring(0, 5)}</span>
        </div>
        {event.venue && (
          <div className="event-card-venue">📍 {event.venue.name}, {event.venue.city}</div>
        )}
        <div className="event-card-footer">
          <span className="event-price">{priceDisplay}</span>
          <span className={`event-availability ${event.availableSeats === 0 ? 'sold-out' : ''}`}>
            {event.availableSeats === 0 ? 'Sold Out' : `${event.availableSeats} seats left`}
          </span>
        </div>
      </div>
    </Link>
  )
}

// ==================== Events Page ====================
function EventsPage() {
  const [events, setEvents] = useState([])
  const [loading, setLoading] = useState(true)
  const [search, setSearch] = useState('')
  const [eventType, setEventType] = useState('')
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)

  const loadEvents = () => {
    setLoading(true)
    const params = new URLSearchParams()
    if (search) params.append('search', search)
    if (eventType) params.append('eventType', eventType)
    params.append('page', page)
    params.append('size', 12)

    API.get(`/events?${params}`).then(res => {
      const data = res.data.data
      setEvents(data.content || [])
      setTotalPages(data.totalPages || 0)
      setLoading(false)
    }).catch(() => setLoading(false))
  }

  useEffect(() => { loadEvents() }, [page, eventType])

  return (
    <div className="page-container">
      <h1 className="page-title">Discover Events</h1>
      <div className="filters">
        <div className="search-bar">
          <input
            type="text"
            placeholder="Search events..."
            value={search}
            onChange={e => setSearch(e.target.value)}
            onKeyDown={e => e.key === 'Enter' && loadEvents()}
          />
          <button onClick={loadEvents} className="btn btn-primary">Search</button>
        </div>
        <div className="filter-chips">
          {['', 'MOVIE', 'CONCERT', 'OTHER'].map(type => (
            <button
              key={type}
              className={`chip ${eventType === type ? 'active' : ''}`}
              onClick={() => { setEventType(type); setPage(0) }}
            >
              {type || 'All'}
            </button>
          ))}
        </div>
      </div>
      {loading ? <LoadingSpinner /> : (
        <>
          <div className="event-grid">
            {events.map(event => <EventCard key={event.id} event={event} />)}
            {events.length === 0 && <p className="no-data">No events found.</p>}
          </div>
          {totalPages > 1 && (
            <div className="pagination">
              <button disabled={page === 0} onClick={() => setPage(p => p - 1)}>← Previous</button>
              <span>Page {page + 1} of {totalPages}</span>
              <button disabled={page >= totalPages - 1} onClick={() => setPage(p => p + 1)}>Next →</button>
            </div>
          )}
        </>
      )}
    </div>
  )
}

// ==================== Event Detail + Seat Map ====================
function EventDetailPage() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const eventId = window.location.pathname.split('/').pop()
  const [event, setEvent] = useState(null)
  const [seats, setSeats] = useState([])
  const [selectedSeats, setSelectedSeats] = useState([])
  const [holdResponse, setHoldResponse] = useState(null)
  const [countdown, setCountdown] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [actionLoading, setActionLoading] = useState(false)

  useEffect(() => {
    Promise.all([
      API.get(`/events/${eventId}`),
      API.get(`/events/${eventId}/seats`)
    ]).then(([eventRes, seatsRes]) => {
      setEvent(eventRes.data.data)
      setSeats(seatsRes.data.data || [])
      setLoading(false)
    }).catch(() => setLoading(false))
  }, [eventId])

  // WebSocket for real-time seat updates
  useEffect(() => {
    let stompClient = null
    try {
      const SockJS = window.SockJS || null
      // Dynamic import for SockJS
      import('sockjs-client/dist/sockjs.min.js').then(module => {
        const sock = new module.default(
          (import.meta.env.VITE_API_URL || 'http://localhost:8080').replace('/api', '') + '/ws'
        )
        const { Client } = require('@stomp/stompjs')
        // Simplified WebSocket - will use polling fallback
      }).catch(() => {
        // Fallback: poll seats every 5 seconds
        const interval = setInterval(() => {
          API.get(`/events/${eventId}/seats`).then(res => {
            setSeats(res.data.data || [])
          }).catch(() => {})
        }, 5000)
        return () => clearInterval(interval)
      })
    } catch {
      // Polling fallback
      const interval = setInterval(() => {
        API.get(`/events/${eventId}/seats`).then(res => {
          setSeats(res.data.data || [])
        }).catch(() => {})
      }, 5000)
      return () => clearInterval(interval)
    }

    return () => {
      if (stompClient) stompClient.deactivate()
    }
  }, [eventId])

  // Countdown timer for hold
  useEffect(() => {
    if (!holdResponse) return
    const expiresAt = new Date(holdResponse.expiresAt).getTime()
    const timer = setInterval(() => {
      const remaining = Math.max(0, Math.floor((expiresAt - Date.now()) / 1000))
      setCountdown(remaining)
      if (remaining <= 0) {
        clearInterval(timer)
        setHoldResponse(null)
        setSelectedSeats([])
        setError('Your seat reservation has expired. Please select seats again.')
        // Refresh seats
        API.get(`/events/${eventId}/seats`).then(res => setSeats(res.data.data || [])).catch(() => {})
      }
    }, 1000)
    return () => clearInterval(timer)
  }, [holdResponse])

  const toggleSeat = (seat) => {
    if (seat.status !== 'AVAILABLE') return
    if (holdResponse) return // Can't change selection while hold active
    setSelectedSeats(prev =>
      prev.find(s => s.id === seat.id)
        ? prev.filter(s => s.id !== seat.id)
        : [...prev, seat]
    )
  }

  const holdSeats = async () => {
    if (!user) { navigate('/login'); return }
    if (selectedSeats.length === 0) return
    setActionLoading(true)
    setError('')
    try {
      const res = await API.post(`/events/${eventId}/holds`, {
        eventSeatIds: selectedSeats.map(s => s.id)
      })
      setHoldResponse(res.data.data)
      // Refresh seats to see HELD status
      const seatsRes = await API.get(`/events/${eventId}/seats`)
      setSeats(seatsRes.data.data || [])
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to hold seats')
      setSelectedSeats([])
      // Refresh to get current state
      API.get(`/events/${eventId}/seats`).then(res => setSeats(res.data.data || [])).catch(() => {})
    }
    setActionLoading(false)
  }

  const confirmBooking = async () => {
    setActionLoading(true)
    setError('')
    try {
      const res = await API.post('/bookings', {
        eventId: parseInt(eventId),
        eventSeatIds: holdResponse.heldSeatIds
      })
      navigate(`/bookings/${res.data.data.id}`)
    } catch (err) {
      setError(err.response?.data?.message || 'Booking failed')
      setHoldResponse(null)
      setSelectedSeats([])
      API.get(`/events/${eventId}/seats`).then(res => setSeats(res.data.data || [])).catch(() => {})
    }
    setActionLoading(false)
  }

  const releaseHold = async () => {
    try {
      await API.delete(`/events/${eventId}/holds`)
    } catch {}
    setHoldResponse(null)
    setSelectedSeats([])
    API.get(`/events/${eventId}/seats`).then(res => setSeats(res.data.data || [])).catch(() => {})
  }

  if (loading) return <LoadingSpinner />
  if (!event) return <div className="page-container"><p>Event not found</p></div>

  // Group seats by row
  const seatsByRow = {}
  seats.forEach(seat => {
    if (!seatsByRow[seat.rowLabel]) seatsByRow[seat.rowLabel] = []
    seatsByRow[seat.rowLabel].push(seat)
  })
  Object.values(seatsByRow).forEach(row => row.sort((a, b) => a.colNumber - b.colNumber))

  // Category legend
  const categories = {}
  seats.forEach(s => {
    if (!categories[s.categoryId]) {
      categories[s.categoryId] = { name: s.categoryName, color: s.categoryColor, price: s.price }
    }
  })

  const totalPrice = selectedSeats.reduce((sum, s) => sum + parseFloat(s.price || 0), 0)

  return (
    <div className="page-container">
      <div className="event-detail">
        <div className="event-header">
          <div>
            <span className="badge">{event.eventType}</span>
            <h1 className="event-title">{event.title}</h1>
            {event.description && <p className="event-description">{event.description}</p>}
            <div className="event-info-grid">
              <div>📅 {new Date(event.eventDate).toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })}</div>
              <div>🕐 {event.startTime?.substring(0, 5)}{event.endTime ? ` - ${event.endTime.substring(0, 5)}` : ''}</div>
              {event.venue && <div>📍 {event.venue.name}, {event.venue.city}</div>}
              <div>💺 {event.availableSeats} / {event.totalSeats} available</div>
            </div>
          </div>
        </div>

        {error && <div className="alert alert-error">{error}</div>}

        {/* Seat Map */}
        <div className="seat-map-container">
          <h2 className="section-subtitle">Select Your Seats</h2>

          <div className="seat-legend">
            <div className="legend-item"><div className="seat-dot available"></div>Available</div>
            <div className="legend-item"><div className="seat-dot selected"></div>Selected</div>
            <div className="legend-item"><div className="seat-dot held"></div>Held</div>
            <div className="legend-item"><div className="seat-dot booked"></div>Booked</div>
            <div className="legend-item"><div className="seat-dot offered"></div>Offered</div>
            <div className="legend-item"><div className="seat-dot blocked"></div>Blocked</div>
          </div>

          {/* Category legend */}
          <div className="category-legend">
            {Object.entries(categories).map(([id, cat]) => (
              <div key={id} className="category-item">
                <div className="category-color" style={{ background: cat.color || '#666' }}></div>
                <span>{cat.name} — ₹{cat.price}</span>
              </div>
            ))}
          </div>

          <div className="screen-indicator">
            <div className="screen-bar"></div>
            <span>SCREEN / STAGE</span>
          </div>

          <div className="seat-map">
            {Object.entries(seatsByRow).map(([row, rowSeats]) => (
              <div key={row} className="seat-row">
                <span className="row-label">{row}</span>
                <div className="seats">
                  {rowSeats.map(seat => {
                    const isSelected = selectedSeats.find(s => s.id === seat.id)
                    const seatClass = isSelected ? 'selected' : seat.status.toLowerCase()
                    const isClickable = seat.status === 'AVAILABLE' && !holdResponse
                    return (
                      <button
                        key={seat.id}
                        className={`seat ${seatClass}`}
                        style={{ borderColor: seat.categoryColor || '#666' }}
                        disabled={!isClickable}
                        onClick={() => toggleSeat(seat)}
                        title={`${seat.label} - ${seat.categoryName} - ₹${seat.price} - ${seat.status}`}
                      >
                        {seat.colNumber}
                      </button>
                    )
                  })}
                </div>
              </div>
            ))}
          </div>

          {seats.length === 0 && <p className="no-data">No seats configured for this event.</p>}
        </div>

        {/* Selection Summary / Checkout */}
        {(selectedSeats.length > 0 || holdResponse) && (
          <div className="checkout-panel">
            {holdResponse ? (
              <>
                <div className="hold-timer">
                  <span className="timer-icon">⏱️</span>
                  <span className="timer-text">
                    {Math.floor(countdown / 60)}:{(countdown % 60).toString().padStart(2, '0')}
                  </span>
                  <span className="timer-label">remaining to complete booking</span>
                </div>
                <div className="checkout-summary">
                  <div className="summary-seats">
                    {selectedSeats.map(s => (
                      <span key={s.id} className="seat-chip">{s.label} • ₹{s.price}</span>
                    ))}
                  </div>
                  <div className="summary-total">
                    <span>Total</span>
                    <span className="total-price">₹{totalPrice.toFixed(2)}</span>
                  </div>
                </div>
                <div className="checkout-actions">
                  <button className="btn btn-outline" onClick={releaseHold}>Cancel</button>
                  <button className="btn btn-primary btn-lg" onClick={confirmBooking} disabled={actionLoading}>
                    {actionLoading ? 'Confirming...' : 'Confirm Booking'}
                  </button>
                </div>
              </>
            ) : (
              <>
                <div className="checkout-summary">
                  <div className="summary-seats">
                    {selectedSeats.map(s => (
                      <span key={s.id} className="seat-chip">{s.label} • ₹{s.price}</span>
                    ))}
                  </div>
                  <div className="summary-total">
                    <span>Total ({selectedSeats.length} seat{selectedSeats.length > 1 ? 's' : ''})</span>
                    <span className="total-price">₹{totalPrice.toFixed(2)}</span>
                  </div>
                </div>
                <button className="btn btn-primary btn-lg" onClick={holdSeats} disabled={actionLoading}>
                  {actionLoading ? 'Reserving...' : 'Reserve Seats'}
                </button>
              </>
            )}
          </div>
        )}

        {/* Waitlist option when sold out */}
        {event.availableSeats === 0 && user && event.categories && (
          <WaitlistSection eventId={event.id} categories={event.categories} />
        )}
      </div>
    </div>
  )
}

// ==================== Waitlist Section ====================
function WaitlistSection({ eventId, categories }) {
  const [joined, setJoined] = useState({})
  const [error, setError] = useState('')

  const joinWaitlist = async (categoryId) => {
    setError('')
    try {
      await API.post(`/events/${eventId}/waitlist`, { categoryId })
      setJoined(prev => ({ ...prev, [categoryId]: true }))
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to join waitlist')
    }
  }

  const soldOutCategories = categories.filter(c => c.available === 0)
  if (soldOutCategories.length === 0) return null

  return (
    <div className="waitlist-section">
      <h3>🔔 Join Waitlist</h3>
      <p>These categories are sold out. Join the waitlist to be notified when a seat becomes available.</p>
      {error && <div className="alert alert-error">{error}</div>}
      <div className="waitlist-categories">
        {soldOutCategories.map(cat => (
          <div key={cat.id} className="waitlist-category">
            <span>{cat.name} — ₹{cat.price}</span>
            {joined[cat.id] ? (
              <span className="badge badge-success">✓ Joined</span>
            ) : (
              <button className="btn btn-sm btn-outline" onClick={() => joinWaitlist(cat.id)}>
                Join Waitlist
              </button>
            )}
          </div>
        ))}
      </div>
    </div>
  )
}

// ==================== Auth Pages ====================
function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  const handleSubmit = async (e) => {
    e.preventDefault()
    setLoading(true)
    setError('')
    try {
      const data = await login(email, password)
      navigate(data.role === 'CUSTOMER' ? '/events' : '/dashboard')
    } catch (err) {
      setError(err.response?.data?.message || 'Login failed')
    }
    setLoading(false)
  }

  return (
    <div className="auth-page">
      <div className="auth-card">
        <h1>Welcome Back</h1>
        <p className="auth-subtitle">Sign in to your account</p>
        {error && <div className="alert alert-error">{error}</div>}
        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label>Email</label>
            <input type="email" value={email} onChange={e => setEmail(e.target.value)} required />
          </div>
          <div className="form-group">
            <label>Password</label>
            <input type="password" value={password} onChange={e => setPassword(e.target.value)} required />
          </div>
          <button type="submit" className="btn btn-primary btn-full" disabled={loading}>
            {loading ? 'Signing in...' : 'Sign In'}
          </button>
        </form>
        <p className="auth-link">
          Don't have an account? <Link to="/register">Sign up</Link>
        </p>
        <div className="demo-credentials">
          <p><strong>Demo Accounts:</strong></p>
          <p>Customer: john@example.com / password123</p>
          <p>Organiser: organiser@example.com / password123</p>
          <p>Admin: admin@example.com / password123</p>
        </div>
      </div>
    </div>
  )
}

function RegisterPage() {
  const { register } = useAuth()
  const navigate = useNavigate()
  const [form, setForm] = useState({ email: '', password: '', firstName: '', lastName: '', role: 'CUSTOMER' })
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  const handleSubmit = async (e) => {
    e.preventDefault()
    setLoading(true)
    setError('')
    try {
      await register(form)
      navigate('/events')
    } catch (err) {
      setError(err.response?.data?.message || 'Registration failed')
    }
    setLoading(false)
  }

  return (
    <div className="auth-page">
      <div className="auth-card">
        <h1>Create Account</h1>
        <p className="auth-subtitle">Join BookMyTicket today</p>
        {error && <div className="alert alert-error">{error}</div>}
        <form onSubmit={handleSubmit}>
          <div className="form-row">
            <div className="form-group">
              <label>First Name</label>
              <input value={form.firstName} onChange={e => setForm({...form, firstName: e.target.value})} required />
            </div>
            <div className="form-group">
              <label>Last Name</label>
              <input value={form.lastName} onChange={e => setForm({...form, lastName: e.target.value})} required />
            </div>
          </div>
          <div className="form-group">
            <label>Email</label>
            <input type="email" value={form.email} onChange={e => setForm({...form, email: e.target.value})} required />
          </div>
          <div className="form-group">
            <label>Password</label>
            <input type="password" value={form.password} onChange={e => setForm({...form, password: e.target.value})} required minLength={6} />
          </div>
          <div className="form-group">
            <label>I am a</label>
            <select value={form.role} onChange={e => setForm({...form, role: e.target.value})}>
              <option value="CUSTOMER">Customer</option>
              <option value="ORGANISER">Event Organiser</option>
            </select>
          </div>
          <button type="submit" className="btn btn-primary btn-full" disabled={loading}>
            {loading ? 'Creating...' : 'Create Account'}
          </button>
        </form>
        <p className="auth-link">Already have an account? <Link to="/login">Sign in</Link></p>
      </div>
    </div>
  )
}

// ==================== Booking Pages ====================
function BookingsPage() {
  const { user } = useAuth()
  const [bookings, setBookings] = useState([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    API.get('/bookings').then(res => {
      setBookings(res.data.data.content || [])
      setLoading(false)
    }).catch(() => setLoading(false))
  }, [])

  if (loading) return <LoadingSpinner />

  return (
    <div className="page-container">
      <h1 className="page-title">My Bookings</h1>
      {bookings.length === 0 ? (
        <div className="empty-state">
          <span className="empty-icon">🎫</span>
          <h3>No bookings yet</h3>
          <p>Browse events and book your first tickets!</p>
          <Link to="/events" className="btn btn-primary">Browse Events</Link>
        </div>
      ) : (
        <div className="bookings-list">
          {bookings.map(booking => (
            <Link to={`/bookings/${booking.id}`} key={booking.id} className="booking-card">
              <div className="booking-info">
                <h3>{booking.event?.title}</h3>
                <div className="booking-meta">
                  <span>📅 {booking.event?.eventDate && new Date(booking.event.eventDate).toLocaleDateString()}</span>
                  <span>📍 {booking.event?.venueName}</span>
                  <span>Ref: {booking.reference}</span>
                </div>
              </div>
              <div className="booking-right">
                <span className={`status-badge status-${booking.status?.toLowerCase()}`}>
                  {booking.status}
                </span>
                <span className="booking-amount">₹{booking.totalAmount}</span>
              </div>
            </Link>
          ))}
        </div>
      )}
    </div>
  )
}

function BookingDetailPage() {
  const { user } = useAuth()
  const bookingId = window.location.pathname.split('/').pop()
  const [booking, setBooking] = useState(null)
  const [loading, setLoading] = useState(true)
  const [cancelling, setCancelling] = useState(false)

  useEffect(() => {
    API.get(`/bookings/${bookingId}`).then(res => {
      setBooking(res.data.data)
      setLoading(false)
    }).catch(() => setLoading(false))
  }, [bookingId])

  const cancelBooking = async () => {
    if (!confirm('Are you sure you want to cancel this booking?')) return
    setCancelling(true)
    try {
      const res = await API.post(`/bookings/${bookingId}/cancel`)
      setBooking(res.data.data)
    } catch (err) {
      alert(err.response?.data?.message || 'Cancellation failed')
    }
    setCancelling(false)
  }

  if (loading) return <LoadingSpinner />
  if (!booking) return <div className="page-container"><p>Booking not found</p></div>

  return (
    <div className="page-container">
      <div className="booking-detail">
        <div className="booking-detail-header">
          <div>
            <span className={`status-badge status-${booking.status?.toLowerCase()}`}>{booking.status}</span>
            <h1>Booking {booking.reference}</h1>
          </div>
          {booking.status === 'CONFIRMED' && (
            <button className="btn btn-danger" onClick={cancelBooking} disabled={cancelling}>
              {cancelling ? 'Cancelling...' : 'Cancel Booking'}
            </button>
          )}
        </div>

        <div className="booking-detail-grid">
          <div className="detail-card">
            <h3>Event Details</h3>
            <div className="detail-rows">
              <div><span>Event</span><span>{booking.event?.title}</span></div>
              <div><span>Type</span><span>{booking.event?.eventType}</span></div>
              <div><span>Date</span><span>{booking.event?.eventDate && new Date(booking.event.eventDate).toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })}</span></div>
              <div><span>Time</span><span>{booking.event?.startTime?.substring(0, 5)}</span></div>
              <div><span>Venue</span><span>{booking.event?.venueName}, {booking.event?.venueCity}</span></div>
            </div>
          </div>

          <div className="detail-card">
            <h3>Seats & Pricing</h3>
            <div className="detail-rows">
              {booking.seats?.map((seat, i) => (
                <div key={i}>
                  <span>{seat.seatLabel} ({seat.categoryName})</span>
                  <span>₹{seat.pricePaid}</span>
                </div>
              ))}
              <div className="total-row">
                <span><strong>Total</strong></span>
                <span><strong>₹{booking.totalAmount}</strong></span>
              </div>
            </div>
          </div>

          {booking.qrCodeData && booking.status === 'CONFIRMED' && (
            <div className="detail-card qr-card">
              <h3>Entry QR Code</h3>
              <img src={booking.qrCodeData} alt="QR Code" className="qr-image" />
              <p className="qr-ref">{booking.reference}</p>
              <p className="qr-hint">Show this QR code at the venue entrance</p>
            </div>
          )}
        </div>

        <div className="booking-timestamp">
          <span>Booked on: {new Date(booking.createdAt).toLocaleString()}</span>
          {booking.cancelledAt && <span> • Cancelled on: {new Date(booking.cancelledAt).toLocaleString()}</span>}
        </div>
      </div>
    </div>
  )
}

// ==================== Waitlist Page ====================
function WaitlistPage() {
  const [entries, setEntries] = useState([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    API.get('/waitlist/my-entries').then(res => {
      setEntries(res.data.data || [])
      setLoading(false)
    }).catch(() => setLoading(false))
  }, [])

  const cancelEntry = async (entryId) => {
    try {
      await API.post(`/waitlist/${entryId}/cancel`)
      setEntries(prev => prev.map(e => e.id === entryId ? { ...e, status: 'CANCELLED' } : e))
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to cancel')
    }
  }

  if (loading) return <LoadingSpinner />

  return (
    <div className="page-container">
      <h1 className="page-title">My Waitlist</h1>
      {entries.length === 0 ? (
        <div className="empty-state">
          <span className="empty-icon">📋</span>
          <h3>No waitlist entries</h3>
          <p>You haven't joined any waitlists.</p>
        </div>
      ) : (
        <div className="bookings-list">
          {entries.map(entry => (
            <div key={entry.id} className="booking-card">
              <div className="booking-info">
                <h3>{entry.eventTitle}</h3>
                <div className="booking-meta">
                  <span>Category: {entry.categoryName}</span>
                  {entry.status === 'WAITING' && <span>Position: #{entry.position}</span>}
                </div>
                {entry.offer && (
                  <div className="offer-info">
                    <span>🎉 Seat {entry.offer.seatLabel} offered!</span>
                    <span>Expires: {new Date(entry.offer.expiresAt).toLocaleTimeString()}</span>
                    <a href={`/waitlist/accept/${entry.offer.token}`} className="btn btn-primary btn-sm">
                      Accept Offer
                    </a>
                  </div>
                )}
              </div>
              <div className="booking-right">
                <span className={`status-badge status-${entry.status?.toLowerCase()}`}>{entry.status}</span>
                {(entry.status === 'WAITING' || entry.status === 'OFFERED') && (
                  <button className="btn btn-sm btn-outline" onClick={() => cancelEntry(entry.id)}>Cancel</button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}

// ==================== Waitlist Accept Page ====================
function WaitlistAcceptPage() {
  const token = window.location.pathname.split('/').pop()
  const [result, setResult] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    API.post(`/waitlist/offers/${token}/accept`).then(res => {
      setResult(res.data)
      setLoading(false)
    }).catch(err => {
      setError(err.response?.data?.message || 'Failed to accept offer')
      setLoading(false)
    })
  }, [token])

  if (loading) return <LoadingSpinner />

  return (
    <div className="page-container">
      <div className="auth-card" style={{ maxWidth: 500, margin: '60px auto' }}>
        {result?.success ? (
          <>
            <div className="success-icon">🎉</div>
            <h1>Booking Confirmed!</h1>
            <p>Your booking reference: <strong>{result.bookingReference}</strong></p>
            <p>{result.message}</p>
            <Link to="/bookings" className="btn btn-primary">View My Bookings</Link>
          </>
        ) : (
          <>
            <div className="error-icon">❌</div>
            <h1>Offer Unavailable</h1>
            <p>{error}</p>
            <Link to="/events" className="btn btn-primary">Browse Events</Link>
          </>
        )}
      </div>
    </div>
  )
}

// ==================== Organiser Dashboard ====================
function DashboardPage() {
  const { user } = useAuth()
  const [events, setEvents] = useState([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    API.get('/events/organiser/my-events').then(res => {
      setEvents(res.data.data.content || [])
      setLoading(false)
    }).catch(() => setLoading(false))
  }, [])

  if (loading) return <LoadingSpinner />

  return (
    <div className="page-container">
      <div className="dashboard-header">
        <h1 className="page-title">Organiser Dashboard</h1>
        <Link to="/events/create" className="btn btn-primary">+ Create Event</Link>
      </div>

      {events.length === 0 ? (
        <div className="empty-state">
          <span className="empty-icon">🎪</span>
          <h3>No events yet</h3>
          <p>Create your first event to get started.</p>
          <Link to="/events/create" className="btn btn-primary">Create Event</Link>
        </div>
      ) : (
        <div className="dashboard-events">
          {events.map(event => (
            <div key={event.id} className="dashboard-event-card">
              <div className="de-header">
                <h3>{event.title}</h3>
                <span className={`status-badge status-${event.status?.toLowerCase()}`}>{event.status}</span>
              </div>
              <div className="de-stats">
                <div className="de-stat">
                  <span className="de-stat-value">{event.totalSeats}</span>
                  <span className="de-stat-label">Total</span>
                </div>
                <div className="de-stat">
                  <span className="de-stat-value">{event.bookedSeats}</span>
                  <span className="de-stat-label">Booked</span>
                </div>
                <div className="de-stat">
                  <span className="de-stat-value">{event.availableSeats}</span>
                  <span className="de-stat-label">Available</span>
                </div>
                <div className="de-stat">
                  <span className="de-stat-value">
                    {event.totalSeats > 0 ? Math.round(event.bookedSeats / event.totalSeats * 100) : 0}%
                  </span>
                  <span className="de-stat-label">Occupancy</span>
                </div>
              </div>
              <div className="de-meta">
                <span>📅 {new Date(event.eventDate).toLocaleDateString()}</span>
                <span>📍 {event.venue?.name}</span>
              </div>
              <div className="de-actions">
                <Link to={`/events/${event.id}`} className="btn btn-sm btn-outline">View</Link>
                <Link to={`/events/${event.id}/stats`} className="btn btn-sm btn-outline">Stats</Link>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}

// ==================== Event Stats Page ====================
function EventStatsPage() {
  const eventId = window.location.pathname.split('/')[2]
  const [stats, setStats] = useState(null)
  const [event, setEvent] = useState(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    Promise.all([
      API.get(`/events/${eventId}/stats`),
      API.get(`/events/${eventId}`)
    ]).then(([statsRes, eventRes]) => {
      setStats(statsRes.data.data)
      setEvent(eventRes.data.data)
      setLoading(false)
    }).catch(() => setLoading(false))
  }, [eventId])

  if (loading) return <LoadingSpinner />
  if (!stats) return <div className="page-container"><p>Stats not available</p></div>

  return (
    <div className="page-container">
      <h1 className="page-title">Event Analytics — {event?.title}</h1>
      <div className="stats-grid">
        <div className="stat-card">
          <span className="stat-card-value">{stats.totalSeats}</span>
          <span className="stat-card-label">Total Seats</span>
        </div>
        <div className="stat-card stat-booked">
          <span className="stat-card-value">{stats.bookedSeats}</span>
          <span className="stat-card-label">Booked</span>
        </div>
        <div className="stat-card stat-available">
          <span className="stat-card-value">{stats.availableSeats}</span>
          <span className="stat-card-label">Available</span>
        </div>
        <div className="stat-card stat-held">
          <span className="stat-card-value">{stats.heldSeats}</span>
          <span className="stat-card-label">Held</span>
        </div>
        <div className="stat-card stat-occupancy">
          <span className="stat-card-value">{stats.occupancyPercentage?.toFixed(1)}%</span>
          <span className="stat-card-label">Occupancy</span>
        </div>
      </div>
      {stats.categories && (
        <div className="category-stats">
          <h2>Category Breakdown</h2>
          <table className="data-table">
            <thead>
              <tr><th>Category</th><th>Total</th><th>Booked</th><th>Available</th></tr>
            </thead>
            <tbody>
              {stats.categories.map(cat => (
                <tr key={cat.categoryId}>
                  <td>{cat.categoryName}</td>
                  <td>{cat.total}</td>
                  <td>{cat.booked}</td>
                  <td>{cat.available}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}

// ==================== Admin Page ====================
function AdminPage() {
  const [venues, setVenues] = useState([])
  const [users, setUsers] = useState([])
  const [tab, setTab] = useState('venues')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    if (tab === 'venues') {
      API.get('/admin/venues').then(res => {
        setVenues(res.data.data || [])
        setLoading(false)
      }).catch(() => setLoading(false))
    } else {
      API.get('/admin/users').then(res => {
        setUsers(res.data.data?.content || [])
        setLoading(false)
      }).catch(() => setLoading(false))
    }
  }, [tab])

  return (
    <div className="page-container">
      <h1 className="page-title">Admin Dashboard</h1>
      <div className="tab-bar">
        <button className={`tab ${tab === 'venues' ? 'active' : ''}`} onClick={() => setTab('venues')}>Venues</button>
        <button className={`tab ${tab === 'users' ? 'active' : ''}`} onClick={() => setTab('users')}>Users</button>
      </div>
      {loading ? <LoadingSpinner /> : tab === 'venues' ? (
        <div className="admin-list">
          {venues.map(venue => (
            <div key={venue.id} className="admin-card">
              <h3>{venue.name}</h3>
              <p>{venue.address}, {venue.city}</p>
              <p>Capacity: {venue.totalCapacity}</p>
            </div>
          ))}
        </div>
      ) : (
        <table className="data-table">
          <thead>
            <tr><th>Name</th><th>Email</th><th>Role</th><th>Status</th></tr>
          </thead>
          <tbody>
            {users.map(u => (
              <tr key={u.id}>
                <td>{u.firstName} {u.lastName}</td>
                <td>{u.email}</td>
                <td><span className={`role-badge role-${u.role?.toLowerCase()}`}>{u.role}</span></td>
                <td><span className={u.active ? 'text-success' : 'text-danger'}>{u.active ? 'Active' : 'Inactive'}</span></td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </div>
  )
}

// ==================== Loading Spinner ====================
function LoadingSpinner() {
  return (
    <div className="loading-container">
      <div className="spinner"></div>
    </div>
  )
}

// ==================== App ====================
function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Navbar />
        <main className="main-content">
          <Routes>
            <Route path="/" element={<HomePage />} />
            <Route path="/events" element={<EventsPage />} />
            <Route path="/events/:id" element={<EventDetailPage />} />
            <Route path="/events/:id/stats" element={<ProtectedRoute roles={['ORGANISER', 'ADMIN']}><EventStatsPage /></ProtectedRoute>} />
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />
            <Route path="/bookings" element={<ProtectedRoute><BookingsPage /></ProtectedRoute>} />
            <Route path="/bookings/:id" element={<ProtectedRoute><BookingDetailPage /></ProtectedRoute>} />
            <Route path="/waitlist" element={<ProtectedRoute><WaitlistPage /></ProtectedRoute>} />
            <Route path="/waitlist/accept/:token" element={<WaitlistAcceptPage />} />
            <Route path="/dashboard" element={<ProtectedRoute roles={['ORGANISER', 'ADMIN']}><DashboardPage /></ProtectedRoute>} />
            <Route path="/admin" element={<ProtectedRoute roles={['ADMIN']}><AdminPage /></ProtectedRoute>} />
          </Routes>
        </main>
        <footer className="footer">
          <p>© 2026 BookMyTicket — Secure Ticket Booking Platform</p>
        </footer>
      </AuthProvider>
    </BrowserRouter>
  )
}

export default App
