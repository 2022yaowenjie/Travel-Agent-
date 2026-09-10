const PLAN_API = '/api/v1/travel-plans'

export class ApiError extends Error {
  constructor(message, status, details) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.details = details
  }
}

async function request(url, options = {}) {
  let response
  try {
    response = await fetch(url, {
      ...options,
      headers: {
        Accept: 'application/json',
        ...(options.body ? { 'Content-Type': 'application/json' } : {}),
        ...options.headers
      }
    })
  } catch (error) {
    throw new ApiError('无法连接后端，请确认 Spring Boot 已在 8080 端口启动。', 0, error)
  }

  const text = await response.text()
  let data = null
  if (text) {
    try {
      data = JSON.parse(text)
    } catch {
      data = { detail: text }
    }
  }

  if (!response.ok) {
    const message = data?.detail || data?.message || `${response.status} ${response.statusText}`
    throw new ApiError(message, response.status, data)
  }
  return data
}

export function createTravelPlan(payload) {
  return request(PLAN_API, {
    method: 'POST',
    body: JSON.stringify(payload)
  })
}

export function getTravelPlan(planId) {
  return request(`${PLAN_API}/${encodeURIComponent(planId)}`)
}

export function adjustTravelPlan(planId, message) {
  return request(`${PLAN_API}/${encodeURIComponent(planId)}/adjustments`, {
    method: 'POST',
    body: JSON.stringify({ message })
  })
}
