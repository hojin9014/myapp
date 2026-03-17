// 협업 도메인 API 공통 요청 래퍼다.
// 팀/멤버/일정 요청을 같은 방식으로 처리하기 위해 응답 파싱과 에러 변환을 공통화한다.
async function request(path, options = {}) {
  const response = await fetch(path, {
    ...options,
    headers: {
      ...(options.body ? { 'Content-Type': 'application/json' } : {}),
      ...options.headers,
    },
  })

  const isJson = response.headers.get('content-type')?.includes('application/json')
  const data = response.status === 204 || !isJson ? null : await response.json()

  if (!response.ok) {
    throw new Error(data?.message ?? '협업 데이터를 처리하는 중 오류가 발생했습니다.')
  }

  return data
}

export function fetchTeams() {
  return request('/teams')
}

export function createTeam(payload) {
  return request('/teams', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function fetchUsers() {
  return request('/users')
}

export function createUser(payload) {
  return request('/users', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function fetchTeamMembers(teamId) {
  return request(`/teams/${teamId}/members`)
}

export function addTeamMember(teamId, payload) {
  return request(`/teams/${teamId}/members`, {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function fetchTeamSchedules(teamId, { from, to } = {}) {
  const params = new URLSearchParams()

  if (from) {
    params.set('from', from)
  }

  if (to) {
    params.set('to', to)
  }

  const query = params.toString()
  const path = query ? `/teams/${teamId}/schedules?${query}` : `/teams/${teamId}/schedules`

  return request(path)
}

export function createTeamSchedule(teamId, payload) {
  return request(`/teams/${teamId}/schedules`, {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function updateTeamSchedule(teamId, scheduleId, payload) {
  return request(`/teams/${teamId}/schedules/${scheduleId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export function deleteTeamSchedule(teamId, scheduleId) {
  return request(`/teams/${teamId}/schedules/${scheduleId}`, {
    method: 'DELETE',
  })
}
