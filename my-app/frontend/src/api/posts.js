// fetch 공통 래퍼다.
// 게시글 API 호출에 필요한 기본 헤더, 응답 파싱, 에러 메시지 변환을 한곳에서 처리한다.
async function request(path, options = {}) {
  const response = await fetch(path, {
    ...options,
    headers: {
      // body가 있을 때만 JSON 헤더를 붙여서 불필요한 헤더 전송을 줄인다.
      ...(options.body ? { 'Content-Type': 'application/json' } : {}),
      ...options.headers,
    },
  })

  // 백엔드가 204 No Content를 줄 수 있으므로, JSON이 없는 응답도 안전하게 처리한다.
  const isJson = response.headers.get('content-type')?.includes('application/json')
  const data = response.status === 204 || !isJson ? null : await response.json()

  if (!response.ok) {
    // 백엔드 예외 핸들러가 내려주는 message를 우선 사용해 사용자에게 더 구체적인 안내를 보여 준다.
    throw new Error(data?.message ?? '요청 처리 중 오류가 발생했습니다.')
  }

  return data
}

// 게시글 목록 조회
export function fetchPosts() {
  return request('/posts')
}

// 게시글 단건 조회
export function fetchPost(id) {
  return request(`/posts/${id}`)
}

// 게시글 생성
export function createPost(payload) {
  return request('/posts', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

// 게시글 수정
export function updatePost(id, payload) {
  return request(`/posts/${id}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

// 게시글 삭제
export function deletePost(id) {
  return request(`/posts/${id}`, {
    method: 'DELETE',
  })
}
