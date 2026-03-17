<script setup>
import { computed, onMounted, reactive, ref } from 'vue'

import { createPost, deletePost, fetchPost, fetchPosts, updatePost } from './api/posts'

// 게시글 목록과 현재 선택된 게시글을 따로 관리해 목록/상세 영역을 독립적으로 갱신한다.
const posts = ref([])
const activePostId = ref(null)
const activePost = ref(null)

// 작성 모드(create)와 수정 모드(edit)를 분리해 버튼/제출 동작을 명확하게 제어한다.
const editorMode = ref('create')

// 목록 조회, 상세 조회, 저장 요청은 서로 다른 로딩 상태를 갖도록 분리했다.
const isListLoading = ref(true)
const isDetailLoading = ref(false)
const isSubmitting = ref(false)

// 성공/실패 메시지는 상단 배너로 보여 주기 위해 별도 상태로 관리한다.
const noticeMessage = ref('')
const errorMessage = ref('')

// 폼 입력 상태는 reactive 객체 하나로 묶어 양방향 바인딩을 단순화했다.
const form = reactive({
  title: '',
  content: '',
})

// 서버에서 받은 날짜 문자열을 한국어 로케일 형식으로 통일해서 보여 준다.
const dateFormatter = new Intl.DateTimeFormat('ko-KR', {
  dateStyle: 'medium',
  timeStyle: 'short',
})

// 화면 상단 통계 카드에서 사용하는 파생 상태들이다.
const totalPosts = computed(() => posts.value.length)

const latestUpdatedAt = computed(() => {
  if (posts.value.length === 0) {
    return '아직 게시글이 없습니다'
  }

  return formatDate(posts.value[0].updatedAt)
})

const editorHeading = computed(() =>
  editorMode.value === 'create' ? '새 글 작성' : '선택한 글 수정',
)

const editorDescription = computed(() =>
  editorMode.value === 'create'
    ? '간단히 입력하고 바로 저장해 보세요.'
    : '현재 선택한 게시글 내용을 편집 중입니다.',
)

const titleLength = computed(() => form.title.trim().length)
const contentLength = computed(() => form.content.trim().length)

onMounted(async () => {
  // 첫 렌더링 직후 목록을 불러와 화면의 기본 상태를 잡는다.
  await loadPosts()
})

// 게시글 목록을 다시 불러오고, 가능하면 기존에 보던 글을 계속 선택 상태로 유지한다.
async function loadPosts(preferredId = activePostId.value) {
  isListLoading.value = true
  clearError()

  try {
    const data = await fetchPosts()
    posts.value = data

    if (data.length === 0) {
      // 게시글이 하나도 없으면 상세 패널도 함께 비운다.
      activePostId.value = null
      activePost.value = null
      return
    }

    // 이전에 선택했던 글이 아직 존재하면 그대로 유지하고,
    // 없으면 가장 먼저 보이는 글을 기본 선택값으로 삼는다.
    const nextId =
      preferredId && data.some((post) => post.id === preferredId) ? preferredId : data[0].id

    await selectPost(nextId, false)
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    isListLoading.value = false
  }
}

// 목록에서 선택한 게시글 상세를 가져온다.
// clearStatus 옵션은 성공 메시지를 유지할지 여부를 제어하기 위해 둔 값이다.
async function selectPost(id, clearStatus = true) {
  if (!id) {
    activePostId.value = null
    activePost.value = null
    return
  }

  if (clearStatus) {
    clearError()
  }

  isDetailLoading.value = true

  try {
    activePost.value = await fetchPost(id)
    activePostId.value = id
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    isDetailLoading.value = false
  }
}

// 작성 모드로 전환하면서 입력 폼을 비운다.
function prepareCreateMode() {
  resetEditorForm()
  clearStatus()
}

// 현재 선택된 게시글 내용을 수정 폼에 채워 넣는다.
function prepareEditMode() {
  if (!activePost.value) {
    return
  }

  editorMode.value = 'edit'
  form.title = activePost.value.title
  form.content = activePost.value.content
  clearStatus()
}

// 작성/수정 공용 제출 함수다.
// 현재 모드에 따라 create API 또는 update API를 호출한다.
async function submitPost() {
  if (isSubmitting.value) {
    return
  }

  isSubmitting.value = true
  clearStatus()

  try {
    const payload = {
      title: form.title,
      content: form.content,
    }

    // 모드에 맞는 API를 선택해 호출한다.
    const savedPost =
      editorMode.value === 'create'
        ? await createPost(payload)
        : await updatePost(activePostId.value, payload)

    noticeMessage.value =
      editorMode.value === 'create'
        ? '게시글을 등록했습니다.'
        : '게시글을 수정했습니다.'

    resetEditorForm()
    await loadPosts(savedPost.id)
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    isSubmitting.value = false
  }
}

// 현재 선택된 글을 삭제한다.
// 사용자의 실수 방지를 위해 브라우저 기본 confirm으로 한 번 더 확인한다.
async function removeSelectedPost() {
  if (!activePost.value || isSubmitting.value) {
    return
  }

  const shouldDelete = window.confirm(`"${activePost.value.title}" 게시글을 삭제할까요?`)

  if (!shouldDelete) {
    return
  }

  const deletedId = activePost.value.id

  isSubmitting.value = true
  clearStatus()

  try {
    await deletePost(deletedId)

    noticeMessage.value = '게시글을 삭제했습니다.'
    resetEditorForm()
    await loadPosts(getFallbackPostId(deletedId))
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    isSubmitting.value = false
  }
}

// 삭제 후에는 방금 지운 글을 제외한 다른 글을 자동 선택하도록 후보 id를 만든다.
function getFallbackPostId(deletedId) {
  const nextPost = posts.value.find((post) => post.id !== deletedId)
  return nextPost?.id ?? null
}

// 작성 모드 초기 상태로 폼을 되돌린다.
function resetEditorForm() {
  editorMode.value = 'create'
  form.title = ''
  form.content = ''
}

// 성공 메시지는 유지하고 에러 메시지만 지우고 싶을 때 사용한다.
function clearError() {
  errorMessage.value = ''
}

// 저장/수정/삭제 전에 이전 상태 메시지를 모두 비운다.
function clearStatus() {
  noticeMessage.value = ''
  errorMessage.value = ''
}

// 날짜 출력 형식을 화면 전체에서 일관되게 유지한다.
function formatDate(value) {
  return dateFormatter.format(new Date(value))
}

// 목록 카드에서는 너무 긴 본문이 레이아웃을 깨지 않도록 짧게 축약해서 보여 준다.
function summarizeContent(content) {
  const normalized = content.replace(/\s+/g, ' ').trim()

  if (normalized.length <= 92) {
    return normalized
  }

  return `${normalized.slice(0, 92)}...`
}
</script>

<template>
  <div class="app-shell">
    <section class="hero">
      <div class="hero-copy">
        <p class="eyebrow">Vue Board Studio</p>
        <h1>게시글을 쓰고, 고치고, 바로 확인하는 단일 작업 화면</h1>
        <p class="hero-description">
          방금 만든 Spring 백엔드 `/posts` API에 연결된 프론트입니다. 목록과 상세, 작성과 수정이
          한 화면 안에서 이어지도록 구성했습니다.
        </p>
      </div>

      <div class="hero-stats">
        <article class="stat-card">
          <span class="stat-label">전체 게시글</span>
          <strong class="stat-value">{{ totalPosts }}</strong>
        </article>

        <article class="stat-card">
          <span class="stat-label">최근 업데이트</span>
          <strong class="stat-value stat-value--small">{{ latestUpdatedAt }}</strong>
        </article>
      </div>
    </section>

    <p v-if="noticeMessage" class="status-banner status-banner--success">{{ noticeMessage }}</p>
    <p v-if="errorMessage" class="status-banner status-banner--error">{{ errorMessage }}</p>

    <section class="workspace">
      <article class="panel editor-panel">
        <div class="panel-header">
          <div>
            <p class="panel-kicker">Editor</p>
            <h2>{{ editorHeading }}</h2>
            <p class="panel-description">{{ editorDescription }}</p>
          </div>

          <div class="panel-actions">
            <button
              class="chip"
              :class="{ 'chip--active': editorMode === 'create' }"
              type="button"
              @click="prepareCreateMode"
            >
              새 글
            </button>
            <button
              class="chip"
              :class="{ 'chip--active': editorMode === 'edit' }"
              type="button"
              :disabled="!activePost"
              @click="prepareEditMode"
            >
              선택 글 수정
            </button>
          </div>
        </div>

        <form class="editor-form" @submit.prevent="submitPost">
          <label class="field">
            <span>제목</span>
            <input
              v-model="form.title"
              type="text"
              maxlength="255"
              placeholder="예: 오늘 작업 기록"
            />
          </label>

          <label class="field">
            <span>내용</span>
            <textarea
              v-model="form.content"
              rows="12"
              placeholder="이 글에서 전달하고 싶은 내용을 적어보세요."
            />
          </label>

          <div class="editor-meta">
            <span>제목 {{ titleLength }}/255</span>
            <span>내용 {{ contentLength }}자</span>
          </div>

          <div class="editor-submit">
            <button class="button button--primary" type="submit" :disabled="isSubmitting">
              {{ isSubmitting ? '저장 중...' : editorMode === 'create' ? '게시글 등록' : '수정 저장' }}
            </button>

            <button
              class="button button--secondary"
              type="button"
              :disabled="isSubmitting || editorMode === 'create'"
              @click="prepareCreateMode"
            >
              작성 모드로 전환
            </button>

            <button
              class="button button--danger"
              type="button"
              :disabled="!activePost || isSubmitting"
              @click="removeSelectedPost"
            >
              선택 글 삭제
            </button>
          </div>
        </form>
      </article>

      <div class="content-column">
        <article class="panel detail-panel">
          <div class="panel-header">
            <div>
              <p class="panel-kicker">Preview</p>
              <h2>선택된 게시글</h2>
              <p class="panel-description">목록에서 글을 누르면 상세 내용을 불러옵니다.</p>
            </div>

            <button class="button button--secondary button--small" type="button" @click="loadPosts()">
              새로고침
            </button>
          </div>

          <div v-if="isDetailLoading" class="empty-card">
            <strong>게시글을 불러오는 중입니다.</strong>
            <p>잠시만 기다려 주세요.</p>
          </div>

          <div v-else-if="activePost" class="post-detail">
            <div class="post-detail-meta">
              <span>#{{ activePost.id }}</span>
              <span>{{ formatDate(activePost.updatedAt) }}</span>
            </div>

            <h3>{{ activePost.title }}</h3>
            <p class="post-detail-body">{{ activePost.content }}</p>

            <div class="post-detail-footer">
              <span>생성 {{ formatDate(activePost.createdAt) }}</span>
              <button class="button button--secondary button--small" type="button" @click="prepareEditMode">
                이 글 수정하기
              </button>
            </div>
          </div>

          <div v-else class="empty-card">
            <strong>아직 선택된 게시글이 없습니다.</strong>
            <p>오른쪽 목록에서 글을 고르거나, 첫 게시글을 작성해 보세요.</p>
          </div>
        </article>

        <article class="panel list-panel">
          <div class="panel-header">
            <div>
              <p class="panel-kicker">Collection</p>
              <h2>게시글 목록</h2>
              <p class="panel-description">최신 글이 위로 오도록 정렬되어 있습니다.</p>
            </div>
          </div>

          <div v-if="isListLoading" class="empty-card">
            <strong>목록을 가져오는 중입니다.</strong>
            <p>백엔드 연결 상태를 확인하고 있어요.</p>
          </div>

          <div v-else-if="posts.length === 0" class="empty-card">
            <strong>아직 작성된 게시글이 없습니다.</strong>
            <p>왼쪽 에디터에서 첫 게시글을 등록해 보세요.</p>
          </div>

          <div v-else class="post-list">
            <button
              v-for="post in posts"
              :key="post.id"
              class="post-card"
              :class="{ 'post-card--active': post.id === activePostId }"
              type="button"
              @click="selectPost(post.id)"
            >
              <div class="post-card-top">
                <span class="post-card-id">#{{ post.id }}</span>
                <span class="post-card-date">{{ formatDate(post.updatedAt) }}</span>
              </div>

              <strong>{{ post.title }}</strong>
              <p>{{ summarizeContent(post.content) }}</p>
            </button>
          </div>
        </article>
      </div>
    </section>
  </div>
</template>

<style scoped>
/* 전체 페이지 레이아웃과 상단 섹션 배치 */
.app-shell {
  display: grid;
  gap: 1.5rem;
}

.hero {
  display: grid;
  gap: 1.5rem;
  padding: 2rem;
  border: 1px solid var(--line-soft);
  border-radius: 32px;
  background:
    radial-gradient(circle at top left, rgba(255, 190, 92, 0.26), transparent 36%),
    radial-gradient(circle at top right, rgba(39, 104, 255, 0.14), transparent 32%),
    linear-gradient(135deg, rgba(255, 250, 240, 0.96), rgba(255, 255, 255, 0.92));
  box-shadow: 0 30px 80px rgba(84, 57, 25, 0.12);
}

/* 상단 소개 문구와 통계 카드 */
.hero-copy h1 {
  max-width: 12ch;
  margin-top: 0.45rem;
  color: var(--ink-strong);
  font-size: clamp(2.3rem, 4.6vw, 4.6rem);
  line-height: 0.98;
  letter-spacing: -0.07em;
}

.eyebrow,
.panel-kicker,
.stat-label {
  color: var(--accent-strong);
  font-size: 0.78rem;
  font-weight: 700;
  letter-spacing: 0.22em;
  text-transform: uppercase;
}

.hero-description,
.panel-description,
.post-card p,
.empty-card p,
.post-detail-body {
  color: var(--ink-muted);
}

.hero-description {
  max-width: 58ch;
  margin-top: 1rem;
  font-size: 1.02rem;
}

.hero-stats {
  display: grid;
  gap: 1rem;
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.stat-card {
  padding: 1.3rem;
  border: 1px solid rgba(120, 78, 16, 0.12);
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(18px);
}

.stat-value {
  display: block;
  margin-top: 0.55rem;
  color: var(--ink-strong);
  font-size: 2.1rem;
  font-weight: 700;
  letter-spacing: -0.06em;
}

.stat-value--small {
  font-size: 1.05rem;
  line-height: 1.4;
}

/* 성공/에러 상태 배너 */
.status-banner {
  padding: 0.95rem 1.1rem;
  border-radius: 18px;
  font-weight: 600;
}

.status-banner--success {
  color: #22511c;
  background: rgba(137, 220, 128, 0.22);
  border: 1px solid rgba(84, 162, 76, 0.22);
}

.status-banner--error {
  color: #7e2d26;
  background: rgba(255, 158, 143, 0.18);
  border: 1px solid rgba(196, 76, 54, 0.22);
}

/* 좌측 에디터 + 우측 상세/목록 영역 */
.workspace {
  display: grid;
  gap: 1.5rem;
}

.panel {
  padding: 1.45rem;
  border: 1px solid var(--line-soft);
  border-radius: 30px;
  background: rgba(255, 255, 255, 0.82);
  box-shadow: 0 20px 60px rgba(72, 48, 21, 0.08);
  animation: rise-in 0.5s ease;
}

/* 데스크톱에서는 에디터를 상단에 고정해 긴 목록에서도 입력 영역이 보이게 한다. */
.editor-panel {
  position: sticky;
  top: 1.25rem;
  align-self: start;
}

.panel-header {
  display: flex;
  gap: 1rem;
  justify-content: space-between;
  align-items: flex-start;
}

.panel-header h2 {
  margin-top: 0.45rem;
  color: var(--ink-strong);
  font-size: 1.7rem;
  letter-spacing: -0.04em;
}

.panel-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  justify-content: flex-end;
}

.chip {
  padding: 0.72rem 0.95rem;
  border: 1px solid rgba(82, 63, 34, 0.16);
  border-radius: 999px;
  color: var(--ink-soft);
  background: rgba(255, 255, 255, 0.9);
  font: inherit;
  font-weight: 600;
  cursor: pointer;
  transition:
    transform 0.18s ease,
    border-color 0.18s ease,
    background-color 0.18s ease;
}

.chip:disabled {
  cursor: not-allowed;
  opacity: 0.45;
}

.chip--active {
  border-color: transparent;
  color: white;
  background: linear-gradient(135deg, #e87438, #d34e2a);
}

/* 입력 폼 영역 */
.editor-form {
  display: grid;
  gap: 1rem;
  margin-top: 1.35rem;
}

.field {
  display: grid;
  gap: 0.45rem;
}

.field span {
  color: var(--ink-soft);
  font-weight: 700;
}

.field input,
.field textarea {
  width: 100%;
  padding: 0.9rem 1rem;
  border: 1px solid rgba(108, 79, 34, 0.14);
  border-radius: 20px;
  background: rgba(254, 252, 247, 0.96);
  color: var(--ink-strong);
  font: inherit;
  transition:
    border-color 0.18s ease,
    box-shadow 0.18s ease,
    transform 0.18s ease;
}

.field textarea {
  min-height: 14rem;
  resize: vertical;
}

.field input:focus,
.field textarea:focus {
  outline: none;
  border-color: rgba(221, 108, 54, 0.48);
  box-shadow: 0 0 0 6px rgba(241, 142, 93, 0.12);
  transform: translateY(-1px);
}

/* 폼 하단 메타 정보와 액션 버튼 */
.editor-meta,
.post-detail-meta,
.post-detail-footer,
.post-card-top {
  display: flex;
  gap: 0.8rem;
  justify-content: space-between;
  align-items: center;
  color: var(--ink-faint);
  font-size: 0.92rem;
}

.editor-submit {
  display: flex;
  flex-wrap: wrap;
  gap: 0.7rem;
}

/* 공통 버튼 스타일 */
.button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: 46px;
  padding: 0.8rem 1.1rem;
  border: 0;
  border-radius: 999px;
  font: inherit;
  font-weight: 700;
  cursor: pointer;
  transition:
    transform 0.18s ease,
    opacity 0.18s ease,
    box-shadow 0.18s ease;
}

.button:hover:not(:disabled),
.chip:hover:not(:disabled),
.post-card:hover {
  transform: translateY(-2px);
}

.button:disabled {
  cursor: not-allowed;
  opacity: 0.5;
}

.button--primary {
  color: white;
  background: linear-gradient(135deg, #1c5169, #0f8292);
  box-shadow: 0 14px 30px rgba(22, 91, 112, 0.24);
}

.button--secondary {
  color: var(--ink-soft);
  background: rgba(255, 245, 230, 0.84);
  border: 1px solid rgba(131, 90, 26, 0.12);
}

.button--danger {
  color: #8c271c;
  background: rgba(255, 217, 207, 0.82);
}

.button--small {
  min-height: 40px;
  padding-inline: 0.95rem;
}

/* 상세 보기 / 빈 상태 카드 */
.content-column {
  display: grid;
  gap: 1.5rem;
}

.post-detail {
  display: grid;
  gap: 1rem;
  margin-top: 1.2rem;
}

.post-detail h3 {
  color: var(--ink-strong);
  font-size: clamp(1.5rem, 2vw, 2rem);
  line-height: 1.1;
  letter-spacing: -0.04em;
}

.post-detail-body {
  white-space: pre-wrap;
  font-size: 1rem;
}

.empty-card {
  display: grid;
  gap: 0.45rem;
  margin-top: 1.2rem;
  padding: 1.2rem;
  border: 1px dashed rgba(123, 83, 20, 0.2);
  border-radius: 22px;
  background: rgba(255, 249, 240, 0.7);
}

.empty-card strong {
  color: var(--ink-strong);
}

/* 게시글 목록 카드 */
.post-list {
  display: grid;
  gap: 0.9rem;
  margin-top: 1.2rem;
}

.post-card {
  display: grid;
  gap: 0.7rem;
  width: 100%;
  padding: 1rem;
  border: 1px solid rgba(111, 74, 14, 0.12);
  border-radius: 22px;
  color: inherit;
  text-align: left;
  background: rgba(255, 255, 255, 0.9);
  cursor: pointer;
  transition:
    transform 0.18s ease,
    border-color 0.18s ease,
    background-color 0.18s ease,
    box-shadow 0.18s ease;
}

.post-card--active {
  border-color: rgba(225, 113, 58, 0.55);
  background: linear-gradient(135deg, rgba(255, 243, 229, 0.96), rgba(255, 255, 255, 0.96));
  box-shadow: 0 18px 30px rgba(208, 122, 61, 0.12);
}

.post-card strong {
  color: var(--ink-strong);
  font-size: 1.08rem;
}

.post-card-id {
  color: var(--accent-strong);
  font-weight: 700;
}

.post-card-date {
  color: var(--ink-faint);
}

/* 반응형 레이아웃 조정 */
@media (min-width: 1040px) {
  .hero {
    grid-template-columns: minmax(0, 1.35fr) minmax(280px, 0.65fr);
    align-items: end;
  }

  .workspace {
    grid-template-columns: minmax(340px, 420px) minmax(0, 1fr);
    align-items: start;
  }
}

@media (max-width: 720px) {
  .hero,
  .panel {
    padding: 1.2rem;
    border-radius: 24px;
  }

  .hero-copy h1 {
    max-width: none;
  }

  .hero-stats {
    grid-template-columns: 1fr;
  }

  .panel-header,
  .editor-meta,
  .post-detail-meta,
  .post-detail-footer,
  .post-card-top {
    flex-direction: column;
    align-items: flex-start;
  }

  .editor-submit {
    flex-direction: column;
  }

  .button,
  .chip {
    width: 100%;
  }
}

/* 등장 애니메이션 */
@keyframes rise-in {
  from {
    opacity: 0;
    transform: translateY(10px);
  }

  to {
    opacity: 1;
    transform: translateY(0);
  }
}
</style>
