package main

import (
	"encoding/json"
	"log"
	"net/http"
	"sync"
	"time"
)

// TargetStatus:
// 개별 대상 URL의 상태 정보를 저장하는 구조체입니다.
type TargetStatus struct {
	URL        string    `json:"url"`         // 검사 대상 URL
	Up         bool      `json:"up"`          // 정상 응답 여부
	StatusCode int       `json:"status_code"` // HTTP 상태 코드
	LatencyMS  int64     `json:"latency_ms"`  // 응답 시간(ms)
	Error      string    `json:"error"`       // 에러 메시지
	CheckedAt  time.Time `json:"checked_at"`  // 마지막 검사 시각
}

// StatusStore:
// 여러 대상의 상태를 동시성 안전하게 저장하는 구조체입니다.
type StatusStore struct {
	mu      sync.RWMutex // 동시 접근 제어용 뮤텍스
	results map[string]TargetStatus
}

// NewStatusStore:
// 상태 저장소를 생성합니다.
//
// 반환값:
//   - *StatusStore: 초기화된 상태 저장소 포인터
func NewStatusStore() *StatusStore {
	return &StatusStore{
		results: make(map[string]TargetStatus),
	}
}

// Set:
// 특정 URL의 상태를 저장합니다.
//
// args:
//   - status TargetStatus: 저장할 대상 상태 정보
func (s *StatusStore) Set(status TargetStatus) {
	s.mu.Lock()
	defer s.mu.Unlock()
	s.results[status.URL] = status
}

// GetAll:
// 현재 저장된 모든 상태를 슬라이스로 반환합니다.
//
// 반환값:
//   - []TargetStatus: 전체 대상 상태 목록
func (s *StatusStore) GetAll() []TargetStatus {
	s.mu.RLock()
	defer s.mu.RUnlock()

	out := make([]TargetStatus, 0, len(s.results))
	for _, v := range s.results {
		out = append(out, v)
	}
	return out
}

// checkTarget:
// 하나의 URL에 대해 HTTP GET 요청을 보내 상태를 검사합니다.
//
// args:
//   - client *http.Client: 재사용할 HTTP 클라이언트
//   - url string: 검사할 대상 URL
//
// 반환값:
//   - TargetStatus: 검사 결과
func checkTarget(client *http.Client, url string) TargetStatus {
	start := time.Now()

	resp, err := client.Get(url)
	elapsed := time.Since(start).Milliseconds()

	status := TargetStatus{
		URL:       url,
		LatencyMS: elapsed,
		CheckedAt: time.Now(),
	}

	if err != nil {
		status.Up = false
		status.Error = err.Error()
		return status
	}
	defer resp.Body.Close()

	status.StatusCode = resp.StatusCode
	status.Up = resp.StatusCode >= 200 && resp.StatusCode < 400
	return status
}

// runChecks:
// 여러 URL을 고루틴으로 병렬 검사한 뒤 저장소에 반영합니다.
//
// args:
//   - client *http.Client: 재사용할 HTTP 클라이언트
//   - urls []string: 검사 대상 URL 목록
//   - store *StatusStore: 결과를 저장할 저장소
func runChecks(client *http.Client, urls []string, store *StatusStore) {
	var wg sync.WaitGroup

	for _, u := range urls {
		url := u
		wg.Add(1)

		go func() {
			defer wg.Done()
			result := checkTarget(client, url)
			store.Set(result)
		}()
	}

	wg.Wait()
}

// statusHandler:
// 현재 저장된 상태를 JSON으로 반환하는 HTTP 핸들러를 생성합니다.
//
// args:
//   - store *StatusStore: 상태 저장소
//
// 반환값:
//   - http.HandlerFunc: /status 엔드포인트용 핸들러
func statusHandler(store *StatusStore) http.HandlerFunc {
	return func(w http.ResponseWriter, r *http.Request) {
		data := store.GetAll()

		w.Header().Set("Content-Type", "application/json; charset=utf-8")
		if err := json.NewEncoder(w).Encode(data); err != nil {
			http.Error(w, "failed to encode response", http.StatusInternalServerError)
			return
		}
	}
}

// rootHandler:
// 서버 기본 안내 문구를 반환하는 HTTP 핸들러입니다.
//
// 반환값:
//   - http.HandlerFunc: 루트 엔드포인트용 핸들러
func rootHandler() http.HandlerFunc {
	return func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Content-Type", "text/plain; charset=utf-8")
		w.Write([]byte("Go Health Checker\nGET /status\n"))
	}
}

// main:
// 프로그램 진입점입니다.
// 대상 URL 목록을 주기적으로 검사하고 HTTP 서버를 실행합니다.
func main() {
	// 검사할 대상 URL 목록입니다.
	targets := []string{
		"https://example.com",
		"https://httpbin.org/status/200",
		"https://httpbin.org/status/503",
	}

	// HTTP 요청 타임아웃을 지정합니다.
	client := &http.Client{
		Timeout: 3 * time.Second,
	}

	// 상태 저장소를 생성합니다.
	store := NewStatusStore()

	// 시작 시 1회 즉시 검사합니다.
	runChecks(client, targets, store)

	// 백그라운드에서 10초마다 상태를 재검사합니다.
	go func() {
		ticker := time.NewTicker(10 * time.Second)
		defer ticker.Stop()

		for range ticker.C {
			runChecks(client, targets, store)
		}
	}()

	// HTTP 라우팅을 등록합니다.
	http.HandleFunc("/", rootHandler())
	http.HandleFunc("/status", statusHandler(store))

	log.Println("server started on :8080")
	log.Fatal(http.ListenAndServe(":8080", nil))
}
