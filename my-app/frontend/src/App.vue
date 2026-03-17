<script setup>
import { computed, onMounted, reactive, ref } from 'vue'

import {
  addTeamMember,
  createTeam,
  createTeamSchedule,
  createUser,
  deleteTeamSchedule,
  fetchUsers,
  fetchTeamMembers,
  fetchTeamSchedules,
  fetchTeams,
  updateTeamSchedule,
} from './api/collaboration'

const SCHEDULE_STATUSES = [
  { value: 'ALL', label: '전체' },
  { value: 'PLANNED', label: '예정' },
  { value: 'IN_PROGRESS', label: '진행 중' },
  { value: 'DONE', label: '완료' },
  { value: 'CANCELED', label: '취소' },
]

const TEAM_ROLES = [
  { value: 'OWNER', label: '소유자' },
  { value: 'ADMIN', label: '관리자' },
  { value: 'MEMBER', label: '멤버' },
]

const users = ref([])
const teams = ref([])
const members = ref([])
const schedules = ref([])
const activeTeamId = ref(null)
const activeScheduleId = ref(null)
const activeSchedule = ref(null)

const scheduleMode = ref('create')
const rangePreset = ref('week')
const statusFilter = ref('ALL')
const fromDate = ref('')
const toDate = ref('')

const isTeamsLoading = ref(true)
const isUsersLoading = ref(true)
const isMembersLoading = ref(false)
const isSchedulesLoading = ref(false)
const isSubmittingUser = ref(false)
const isSubmittingTeam = ref(false)
const isSubmittingMember = ref(false)
const isSubmittingSchedule = ref(false)

const noticeMessage = ref('')
const errorMessage = ref('')

const userForm = reactive({
  name: '',
  email: '',
})

const teamForm = reactive({
  name: '',
  description: '',
})

const memberForm = reactive({
  userId: '',
  role: 'MEMBER',
})

const scheduleForm = reactive(buildScheduleForm())

const dateFormatter = new Intl.DateTimeFormat('ko-KR', { dateStyle: 'medium' })
const dateTimeFormatter = new Intl.DateTimeFormat('ko-KR', {
  dateStyle: 'medium',
  timeStyle: 'short',
})
const weekdayFormatter = new Intl.DateTimeFormat('ko-KR', {
  month: 'long',
  day: 'numeric',
  weekday: 'short',
})
const timeFormatter = new Intl.DateTimeFormat('ko-KR', {
  hour: 'numeric',
  minute: '2-digit',
})

const activeTeam = computed(() => teams.value.find((team) => team.id === activeTeamId.value) ?? null)
const memberUserIds = computed(() => new Set(members.value.map((member) => member.userId)))

const visibleMembersCount = computed(() => {
  if (members.value.length > 0) {
    return members.value.length
  }

  return activeTeam.value?.memberCount ?? 0
})

const totalTeams = computed(() => teams.value.length)
const availableUsers = computed(() => users.value.filter((user) => !memberUserIds.value.has(user.id)))

const schedulesByStatus = computed(() =>
  schedules.value.reduce(
    (accumulator, schedule) => {
      accumulator.ALL += 1
      accumulator[schedule.status] = (accumulator[schedule.status] ?? 0) + 1
      return accumulator
    },
    {
      ALL: 0,
      PLANNED: 0,
      IN_PROGRESS: 0,
      DONE: 0,
      CANCELED: 0,
    },
  ),
)

const filteredSchedules = computed(() => {
  if (statusFilter.value === 'ALL') {
    return schedules.value
  }

  return schedules.value.filter((schedule) => schedule.status === statusFilter.value)
})

const groupedSchedules = computed(() => {
  const groups = new Map()

  for (const schedule of filteredSchedules.value) {
    const key = schedule.startAt.slice(0, 10)

    if (!groups.has(key)) {
      groups.set(key, [])
    }

    groups.get(key).push(schedule)
  }

  return [...groups.entries()].map(([dateKey, items]) => ({
    dateKey,
    label: formatDateHeading(dateKey),
    count: items.length,
    items,
  }))
})

const scheduleEditorHeading = computed(() =>
  scheduleMode.value === 'create' ? '새 일정 만들기' : '선택 일정 수정',
)

const scheduleEditorDescription = computed(() =>
  scheduleMode.value === 'create'
    ? '팀이 함께 볼 일정 카드를 등록합니다.'
    : '현재 선택된 일정 내용을 팀 보드에 맞게 갱신합니다.',
)

const titleLength = computed(() => scheduleForm.title.trim().length)

const completionRate = computed(() => {
  if (schedules.value.length === 0) {
    return '0%'
  }

  const doneCount = schedulesByStatus.value.DONE ?? 0
  return `${Math.round((doneCount / schedules.value.length) * 100)}%`
})

const rangeLabel = computed(() => {
  if (!fromDate.value || !toDate.value) {
    return '기간을 선택해 주세요'
  }

  return `${formatDateOnly(fromDate.value)} - ${formatDateOnly(toDate.value)}`
})

onMounted(async () => {
  applyRangePreset('week', false)
  await Promise.all([loadUsers(), loadTeams()])
})

async function loadUsers(preferredUserId = memberForm.userId) {
  isUsersLoading.value = true

  try {
    const data = await fetchUsers()
    users.value = data
    alignMemberSelection(preferredUserId)
  } catch (error) {
    errorMessage.value = error.message
    users.value = []
    memberForm.userId = ''
  } finally {
    isUsersLoading.value = false
  }
}

async function loadTeams(preferredTeamId = activeTeamId.value, preferredScheduleId = activeScheduleId.value) {
  isTeamsLoading.value = true
  clearError()

  try {
    const data = await fetchTeams()
    teams.value = data

    if (data.length === 0) {
      activeTeamId.value = null
      members.value = []
      schedules.value = []
      activeScheduleId.value = null
      activeSchedule.value = null
      resetScheduleForm(false)
      return
    }

    const nextTeamId =
      preferredTeamId && data.some((team) => team.id === preferredTeamId) ? preferredTeamId : data[0].id

    await loadTeamWorkspace(nextTeamId, preferredScheduleId)
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    isTeamsLoading.value = false
  }
}

async function loadTeamWorkspace(teamId, preferredScheduleId = activeScheduleId.value) {
  if (!teamId) {
    return
  }

  activeTeamId.value = teamId
  isMembersLoading.value = true
  isSchedulesLoading.value = true
  clearError()

  try {
    const [memberData, scheduleData] = await Promise.all([
      fetchTeamMembers(teamId),
      fetchTeamSchedules(teamId, {
        from: fromDate.value,
        to: toDate.value,
      }),
    ])

    members.value = memberData
    schedules.value = scheduleData
    syncActiveSchedule(preferredScheduleId)
    alignMemberSelection()
  } catch (error) {
    errorMessage.value = error.message
    members.value = []
    schedules.value = []
    activeScheduleId.value = null
    activeSchedule.value = null
    alignMemberSelection()
  } finally {
    isMembersLoading.value = false
    isSchedulesLoading.value = false
  }
}

function syncActiveSchedule(preferredScheduleId = activeScheduleId.value) {
  if (schedules.value.length === 0) {
    activeScheduleId.value = null
    activeSchedule.value = null

    if (scheduleMode.value === 'edit') {
      resetScheduleForm(false)
    }
    return
  }

  const nextSchedule =
    schedules.value.find((schedule) => schedule.id === preferredScheduleId) ?? schedules.value[0]

  activeScheduleId.value = nextSchedule.id
  activeSchedule.value = nextSchedule

  if (scheduleMode.value === 'edit') {
    fillScheduleForm(nextSchedule)
  }
}

async function selectTeam(teamId) {
  if (teamId === activeTeamId.value) {
    return
  }

  clearStatus()
  resetScheduleForm(false)
  await loadTeamWorkspace(teamId, null)
}

function selectSchedule(scheduleId) {
  const selected = schedules.value.find((schedule) => schedule.id === scheduleId)
  if (!selected) {
    return
  }

  activeScheduleId.value = selected.id
  activeSchedule.value = selected
  clearError()

  if (scheduleMode.value === 'edit') {
    fillScheduleForm(selected)
  }
}

function prepareScheduleCreateMode(clearState = true) {
  resetScheduleForm(clearState)
}

function prepareScheduleEditMode() {
  if (!activeSchedule.value) {
    return
  }

  scheduleMode.value = 'edit'
  fillScheduleForm(activeSchedule.value)
  clearStatus()
}

function alignMemberSelection(preferredUserId = memberForm.userId) {
  if (availableUsers.value.length === 0) {
    memberForm.userId = ''
    return
  }

  const parsedPreferredUserId = preferredUserId ? Number(preferredUserId) : null
  const nextUser =
    availableUsers.value.find((user) => user.id === parsedPreferredUserId) ?? availableUsers.value[0]

  memberForm.userId = String(nextUser.id)
}

async function submitUser() {
  if (isSubmittingUser.value) {
    return
  }

  isSubmittingUser.value = true
  clearStatus()

  try {
    const createdUser = await createUser({
      name: userForm.name,
      email: userForm.email,
    })

    userForm.name = ''
    userForm.email = ''
    noticeMessage.value = '새 협업 사용자를 등록했습니다.'
    await loadUsers(createdUser.id)
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    isSubmittingUser.value = false
  }
}

async function submitTeam() {
  if (isSubmittingTeam.value) {
    return
  }

  isSubmittingTeam.value = true
  clearStatus()

  try {
    const createdTeam = await createTeam({
      name: teamForm.name,
      description: teamForm.description,
    })

    teamForm.name = ''
    teamForm.description = ''
    noticeMessage.value = '새 팀 공간을 만들었습니다.'
    await loadTeams(createdTeam.id, null)
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    isSubmittingTeam.value = false
  }
}

async function submitMember() {
  if (!activeTeamId.value || !memberForm.userId || isSubmittingMember.value) {
    return
  }

  isSubmittingMember.value = true
  clearStatus()

  try {
    await addTeamMember(activeTeamId.value, {
      userId: Number(memberForm.userId),
      role: memberForm.role,
    })

    noticeMessage.value = '선택한 사용자를 팀 멤버로 추가했습니다.'
    memberForm.role = 'MEMBER'
    await loadTeams(activeTeamId.value, activeScheduleId.value)
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    isSubmittingMember.value = false
  }
}

async function submitSchedule() {
  if (!activeTeamId.value || isSubmittingSchedule.value) {
    return
  }

  isSubmittingSchedule.value = true
  clearStatus()

  const wasEditMode = scheduleMode.value === 'edit'

  try {
    const payload = {
      title: scheduleForm.title,
      description: scheduleForm.description,
      startAt: ensureDateTimeWithSeconds(scheduleForm.startAt),
      endAt: ensureDateTimeWithSeconds(scheduleForm.endAt),
      allDay: scheduleForm.allDay,
      status: scheduleForm.status,
    }

    const savedSchedule = wasEditMode
      ? await updateTeamSchedule(activeTeamId.value, activeScheduleId.value, payload)
      : await createTeamSchedule(activeTeamId.value, payload)

    await loadTeamWorkspace(activeTeamId.value, savedSchedule.id)

    noticeMessage.value = wasEditMode
      ? '선택한 일정을 수정했습니다.'
      : '새 팀 일정을 등록했습니다.'

    if (wasEditMode) {
      scheduleMode.value = 'edit'
      if (activeSchedule.value) {
        fillScheduleForm(activeSchedule.value)
      }
    } else {
      resetScheduleForm(false)
    }
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    isSubmittingSchedule.value = false
  }
}

async function removeSelectedSchedule() {
  if (!activeTeamId.value || !activeSchedule.value || isSubmittingSchedule.value) {
    return
  }

  const shouldDelete = window.confirm(`"${activeSchedule.value.title}" 일정을 삭제할까요?`)
  if (!shouldDelete) {
    return
  }

  const deletedId = activeSchedule.value.id

  isSubmittingSchedule.value = true
  clearStatus()

  try {
    await deleteTeamSchedule(activeTeamId.value, deletedId)
    resetScheduleForm(false)
    noticeMessage.value = '일정을 삭제했습니다.'
    await loadTeamWorkspace(activeTeamId.value, getFallbackScheduleId(deletedId))
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    isSubmittingSchedule.value = false
  }
}

function getFallbackScheduleId(deletedId) {
  const nextSchedule = schedules.value.find((schedule) => schedule.id !== deletedId)
  return nextSchedule?.id ?? null
}

async function refreshWorkspace() {
  if (!activeTeamId.value) {
    await loadTeams()
    return
  }

  await loadTeamWorkspace(activeTeamId.value, activeScheduleId.value)
}

async function applyRangePreset(preset, shouldReload = true) {
  rangePreset.value = preset

  const today = new Date()
  let start
  let end

  if (preset === 'month') {
    start = new Date(today.getFullYear(), today.getMonth(), 1)
    end = new Date(today.getFullYear(), today.getMonth() + 1, 0)
  } else {
    start = getStartOfWeek(today)
    end = addDays(start, 6)
  }

  fromDate.value = formatDateInput(start)
  toDate.value = formatDateInput(end)

  if (scheduleMode.value === 'create') {
    resetScheduleForm(false)
  }

  if (shouldReload && activeTeamId.value) {
    await loadTeamWorkspace(activeTeamId.value, activeScheduleId.value)
  }
}

async function applyCustomRange() {
  rangePreset.value = 'custom'

  if (scheduleMode.value === 'create') {
    resetScheduleForm(false)
  }

  if (activeTeamId.value) {
    await loadTeamWorkspace(activeTeamId.value, activeScheduleId.value)
  }
}

function resetScheduleForm(clearState = true) {
  scheduleMode.value = 'create'

  const defaults = buildScheduleForm(fromDate.value)
  scheduleForm.title = defaults.title
  scheduleForm.description = defaults.description
  scheduleForm.startAt = defaults.startAt
  scheduleForm.endAt = defaults.endAt
  scheduleForm.allDay = defaults.allDay
  scheduleForm.status = defaults.status

  if (clearState) {
    clearStatus()
  }
}

function fillScheduleForm(schedule) {
  scheduleForm.title = schedule.title
  scheduleForm.description = schedule.description ?? ''
  scheduleForm.startAt = normalizeDateTimeInput(schedule.startAt)
  scheduleForm.endAt = normalizeDateTimeInput(schedule.endAt)
  scheduleForm.allDay = schedule.allDay
  scheduleForm.status = schedule.status
}

function clearError() {
  errorMessage.value = ''
}

function clearStatus() {
  noticeMessage.value = ''
  errorMessage.value = ''
}

function formatDateOnly(dateLike) {
  return dateFormatter.format(createLocalDate(dateLike))
}

function formatDateHeading(dateLike) {
  return weekdayFormatter.format(createLocalDate(dateLike))
}

function formatDateTime(dateLike) {
  return dateTimeFormatter.format(new Date(dateLike))
}

function formatTimeRange(schedule) {
  if (schedule.allDay) {
    return '하루 종일'
  }

  return `${timeFormatter.format(new Date(schedule.startAt))} - ${timeFormatter.format(new Date(schedule.endAt))}`
}

function formatStatus(status) {
  return SCHEDULE_STATUSES.find((item) => item.value === status)?.label ?? status
}

function formatRole(role) {
  return TEAM_ROLES.find((item) => item.value === role)?.label ?? role
}

function summarizeText(text, maxLength = 110) {
  const normalized = (text ?? '').replace(/\s+/g, ' ').trim()

  if (!normalized) {
    return '설명이 아직 등록되지 않았습니다.'
  }

  if (normalized.length <= maxLength) {
    return normalized
  }

  return `${normalized.slice(0, maxLength)}...`
}

function statusClassName(status) {
  return `status-badge--${status.toLowerCase().replace('_', '-')}`
}

function buildScheduleForm(baseDate = null) {
  const anchor = baseDate ? createLocalDate(baseDate) : new Date()
  const start = new Date(anchor)
  start.setHours(9, 0, 0, 0)

  const end = new Date(start)
  end.setHours(10, 0, 0, 0)

  return {
    title: '',
    description: '',
    startAt: formatDateTimeInput(start),
    endAt: formatDateTimeInput(end),
    allDay: false,
    status: 'PLANNED',
  }
}

function getStartOfWeek(date) {
  const value = new Date(date)
  const day = (value.getDay() + 6) % 7
  value.setDate(value.getDate() - day)
  value.setHours(0, 0, 0, 0)
  return value
}

function addDays(date, amount) {
  const value = new Date(date)
  value.setDate(value.getDate() + amount)
  return value
}

function formatDateInput(date) {
  const year = date.getFullYear()
  const month = `${date.getMonth() + 1}`.padStart(2, '0')
  const day = `${date.getDate()}`.padStart(2, '0')
  return `${year}-${month}-${day}`
}

function formatDateTimeInput(date) {
  const datePart = formatDateInput(date)
  const hours = `${date.getHours()}`.padStart(2, '0')
  const minutes = `${date.getMinutes()}`.padStart(2, '0')
  return `${datePart}T${hours}:${minutes}`
}

function normalizeDateTimeInput(value) {
  return value.slice(0, 16)
}

function ensureDateTimeWithSeconds(value) {
  return value.length === 16 ? `${value}:00` : value
}

function createLocalDate(value) {
  if (value instanceof Date) {
    return new Date(value)
  }

  if (typeof value === 'string' && value.length === 10) {
    const [year, month, day] = value.split('-').map(Number)
    return new Date(year, month - 1, day)
  }

  return new Date(value)
}
</script>

<template>
  <div class="app-shell">
    <section class="hero">
      <div class="hero-copy">
        <p class="eyebrow">Team Schedule Hub</p>
        <h1>팀 일정, 상태 공유, 일정 보드 확인이 한 화면에서 이어지는 협업 홈</h1>
        <p class="hero-description">
          백엔드는 유지한 채 화면 구조를 팀 협업 일정관리용으로 바꿨습니다. 팀을 고르고,
          기간을 바꾸고, 공용 일정을 등록하거나 수정하는 흐름을 중심으로 재구성했습니다.
        </p>
      </div>

      <div class="hero-stats">
        <article class="stat-card">
          <span class="stat-label">전체 팀</span>
          <strong class="stat-value">{{ totalTeams }}</strong>
        </article>

        <article class="stat-card">
          <span class="stat-label">활성 팀 멤버</span>
          <strong class="stat-value">{{ visibleMembersCount }}</strong>
        </article>

        <article class="stat-card">
          <span class="stat-label">조회 기간 일정</span>
          <strong class="stat-value">{{ schedulesByStatus.ALL }}</strong>
        </article>

        <article class="stat-card">
          <span class="stat-label">완료율</span>
          <strong class="stat-value">{{ completionRate }}</strong>
        </article>
      </div>
    </section>

    <p v-if="noticeMessage" class="status-banner status-banner--success">{{ noticeMessage }}</p>
    <p v-if="errorMessage" class="status-banner status-banner--error">{{ errorMessage }}</p>

    <section class="board-layout">
      <aside class="panel sidebar">
        <div class="sidebar-header">
          <div>
            <p class="panel-kicker">Workspace</p>
            <h2>팀 공간</h2>
            <p class="panel-description">좌측에서 현재 작업할 팀을 선택합니다.</p>
          </div>

          <button class="button button--secondary button--small" type="button" @click="refreshWorkspace">
            새로고침
          </button>
        </div>

        <div v-if="isTeamsLoading" class="empty-card">
          <strong>팀 목록을 불러오는 중입니다.</strong>
          <p>협업 공간 정보를 확인하고 있어요.</p>
        </div>

        <div v-else-if="teams.length === 0" class="empty-card">
          <strong>아직 팀이 없습니다.</strong>
          <p>아래 폼에서 첫 팀 공간을 만들어 보세요.</p>
        </div>

        <div v-else class="team-list">
          <button
            v-for="team in teams"
            :key="team.id"
            class="team-card"
            :class="{ 'team-card--active': team.id === activeTeamId }"
            type="button"
            @click="selectTeam(team.id)"
          >
            <div class="team-card-top">
              <strong>{{ team.name }}</strong>
              <span>{{ team.memberCount }}명</span>
            </div>
            <p>{{ summarizeText(team.description, 70) }}</p>
          </button>
        </div>

        <section class="sidebar-section">
          <div class="section-heading">
            <div>
              <p class="panel-kicker">Members</p>
              <h3>팀 멤버</h3>
            </div>
            <span class="section-count">{{ visibleMembersCount }}명</span>
          </div>

          <div v-if="!activeTeam" class="empty-card empty-card--compact">
            <strong>팀을 먼저 선택해 주세요.</strong>
          </div>

          <div v-else-if="isMembersLoading" class="empty-card empty-card--compact">
            <strong>멤버 정보를 가져오는 중입니다.</strong>
          </div>

          <div v-else-if="members.length === 0" class="empty-card empty-card--compact">
            <strong>아직 등록된 팀 멤버가 없습니다.</strong>
            <p>백엔드의 `/users`, `/teams/{teamId}/members` API와 이어서 확장할 수 있습니다.</p>
          </div>

          <div v-else class="member-list">
            <article v-for="member in members" :key="member.id" class="member-card">
              <div>
                <strong>{{ member.userName }}</strong>
                <p>{{ member.userEmail }}</p>
              </div>
              <span class="member-role">{{ formatRole(member.role) }}</span>
            </article>
          </div>
        </section>

        <section class="sidebar-section">
          <div class="section-heading">
            <div>
              <p class="panel-kicker">Directory</p>
              <h3>사용자 디렉터리</h3>
            </div>
            <span class="section-count">{{ users.length }}명</span>
          </div>

          <div v-if="isUsersLoading" class="empty-card empty-card--compact">
            <strong>사용자 목록을 불러오는 중입니다.</strong>
          </div>

          <div v-else-if="users.length === 0" class="empty-card empty-card--compact">
            <strong>등록된 사용자가 아직 없습니다.</strong>
            <p>팀에 추가할 협업 사용자를 먼저 만들어 주세요.</p>
          </div>

          <div v-else class="user-list">
            <article v-for="user in users" :key="user.id" class="user-card">
              <div>
                <strong>{{ user.name }}</strong>
                <p>{{ user.email }}</p>
              </div>
              <span class="user-badge" :class="{ 'user-badge--linked': memberUserIds.has(user.id) }">
                {{ memberUserIds.has(user.id) ? '참여 중' : '대기 중' }}
              </span>
            </article>
          </div>

          <form class="mini-form" @submit.prevent="submitUser">
            <label class="field">
              <span>이름</span>
              <input v-model="userForm.name" type="text" maxlength="100" placeholder="예: 김민수" />
            </label>

            <label class="field">
              <span>이메일</span>
              <input
                v-model="userForm.email"
                type="email"
                maxlength="255"
                placeholder="예: minsu@teamhub.dev"
              />
            </label>

            <button class="button button--secondary" type="submit" :disabled="isSubmittingUser">
              {{ isSubmittingUser ? '등록 중...' : '사용자 등록' }}
            </button>
          </form>
        </section>

        <section class="sidebar-section">
          <div class="section-heading">
            <div>
              <p class="panel-kicker">Assign Member</p>
              <h3>팀에 멤버 추가</h3>
            </div>
            <span class="section-count">
              {{ activeTeam ? `${availableUsers.length}명 대기` : '팀 선택 필요' }}
            </span>
          </div>

          <div v-if="!activeTeam" class="empty-card empty-card--compact">
            <strong>어느 팀에 멤버를 넣을지 먼저 선택해 주세요.</strong>
          </div>

          <div v-else-if="isUsersLoading" class="empty-card empty-card--compact">
            <strong>추가 가능한 사용자를 확인하는 중입니다.</strong>
          </div>

          <div v-else-if="users.length === 0" class="empty-card empty-card--compact">
            <strong>추가할 사용자가 없습니다.</strong>
            <p>바로 위 섹션에서 사용자를 먼저 등록할 수 있습니다.</p>
          </div>

          <div v-else-if="availableUsers.length === 0" class="empty-card empty-card--compact">
            <strong>현재 선택한 팀에는 이미 모든 사용자가 참여 중입니다.</strong>
            <p>새 사용자를 만든 뒤 이 팀에 연결해 보세요.</p>
          </div>

          <form v-else class="mini-form" @submit.prevent="submitMember">
            <label class="field">
              <span>추가할 사용자</span>
              <select v-model="memberForm.userId">
                <option v-for="user in availableUsers" :key="user.id" :value="String(user.id)">
                  {{ user.name }} · {{ user.email }}
                </option>
              </select>
            </label>

            <label class="field">
              <span>권한</span>
              <select v-model="memberForm.role">
                <option v-for="role in TEAM_ROLES" :key="role.value" :value="role.value">
                  {{ role.label }}
                </option>
              </select>
            </label>

            <button class="button button--secondary" type="submit" :disabled="isSubmittingMember">
              {{ isSubmittingMember ? '추가 중...' : '팀 멤버 추가' }}
            </button>
          </form>
        </section>

        <section class="sidebar-section">
          <div class="section-heading">
            <div>
              <p class="panel-kicker">Create Team</p>
              <h3>새 팀 만들기</h3>
            </div>
          </div>

          <form class="mini-form" @submit.prevent="submitTeam">
            <label class="field">
              <span>팀 이름</span>
              <input v-model="teamForm.name" type="text" maxlength="100" placeholder="예: Product Squad" />
            </label>

            <label class="field">
              <span>팀 설명</span>
              <textarea
                v-model="teamForm.description"
                rows="4"
                placeholder="이 팀이 어떤 협업을 하는지 간단히 적어 주세요."
              />
            </label>

            <button class="button button--primary" type="submit" :disabled="isSubmittingTeam">
              {{ isSubmittingTeam ? '생성 중...' : '팀 공간 생성' }}
            </button>
          </form>
        </section>
      </aside>

      <main class="board-column">
        <article class="panel toolbar-panel">
          <div class="toolbar-row">
            <div>
              <p class="panel-kicker">Range</p>
              <h2>일정 보드 범위</h2>
              <p class="panel-description">{{ rangeLabel }}</p>
            </div>

            <div class="preset-row">
              <button
                class="chip"
                :class="{ 'chip--active': rangePreset === 'week' }"
                type="button"
                @click="applyRangePreset('week')"
              >
                이번 주
              </button>
              <button
                class="chip"
                :class="{ 'chip--active': rangePreset === 'month' }"
                type="button"
                @click="applyRangePreset('month')"
              >
                이번 달
              </button>
            </div>
          </div>

          <div class="toolbar-grid">
            <label class="field field--compact">
              <span>시작일</span>
              <input v-model="fromDate" type="date" />
            </label>

            <label class="field field--compact">
              <span>종료일</span>
              <input v-model="toDate" type="date" />
            </label>

            <button class="button button--secondary" type="button" @click="applyCustomRange">
              커스텀 범위 적용
            </button>

            <button class="button button--primary" type="button" @click="prepareScheduleCreateMode">
              새 일정 모드
            </button>
          </div>

          <div class="status-filter-row">
            <button
              v-for="status in SCHEDULE_STATUSES"
              :key="status.value"
              class="status-chip"
              :class="{ 'status-chip--active': statusFilter === status.value }"
              type="button"
              @click="statusFilter = status.value"
            >
              <span>{{ status.label }}</span>
              <strong>{{ schedulesByStatus[status.value] ?? 0 }}</strong>
            </button>
          </div>
        </article>

        <article class="panel agenda-panel">
          <div class="panel-header">
            <div>
              <p class="panel-kicker">Board</p>
              <h2>{{ activeTeam ? `${activeTeam.name} 일정 보드` : '팀 일정 보드' }}</h2>
              <p class="panel-description">
                {{
                  activeTeam
                    ? activeTeam.description || '이 팀의 협업 일정이 여기에 모입니다.'
                    : '좌측에서 팀을 선택하면 일정 보드가 열립니다.'
                }}
              </p>
            </div>
          </div>

          <div v-if="!activeTeam" class="empty-card">
            <strong>아직 선택된 팀이 없습니다.</strong>
            <p>좌측에서 팀을 선택하거나 새 팀을 생성해 보세요.</p>
          </div>

          <div v-else-if="isSchedulesLoading" class="empty-card">
            <strong>일정 보드를 불러오는 중입니다.</strong>
            <p>선택한 기간의 팀 일정을 정리하고 있어요.</p>
          </div>

          <div v-else-if="groupedSchedules.length === 0" class="empty-card">
            <strong>선택한 범위에 일정이 없습니다.</strong>
            <p>아래 패널에서 새로운 팀 일정을 등록해 보세요.</p>
          </div>

          <div v-else class="agenda-groups">
            <section v-for="group in groupedSchedules" :key="group.dateKey" class="agenda-group">
              <div class="agenda-group-header">
                <div>
                  <p class="agenda-date">{{ group.label }}</p>
                  <strong>{{ group.count }}개 일정</strong>
                </div>
              </div>

              <div class="schedule-grid">
                <button
                  v-for="schedule in group.items"
                  :key="schedule.id"
                  class="schedule-card"
                  :class="{ 'schedule-card--active': schedule.id === activeScheduleId }"
                  type="button"
                  @click="selectSchedule(schedule.id)"
                >
                  <div class="schedule-card-top">
                    <span class="status-badge" :class="statusClassName(schedule.status)">
                      {{ formatStatus(schedule.status) }}
                    </span>
                    <span class="schedule-time">{{ formatTimeRange(schedule) }}</span>
                  </div>

                  <strong>{{ schedule.title }}</strong>
                  <p>{{ summarizeText(schedule.description) }}</p>

                  <div class="schedule-card-footer">
                    <span>#{{ schedule.id }}</span>
                    <span>{{ formatDateTime(schedule.updatedAt) }}</span>
                  </div>
                </button>
              </div>
            </section>
          </div>
        </article>

        <section class="detail-column">
          <article class="panel detail-panel">
            <div class="panel-header">
              <div>
                <p class="panel-kicker">Focus</p>
                <h2>선택 일정 상세</h2>
                <p class="panel-description">보드에서 카드를 선택하면 상세 정보가 여기에 표시됩니다.</p>
              </div>

              <button
                class="button button--secondary button--small"
                type="button"
                :disabled="!activeSchedule"
                @click="prepareScheduleEditMode"
              >
                일정 수정
              </button>
            </div>

            <div v-if="activeSchedule" class="schedule-detail">
              <div class="detail-meta-row">
                <span>#{{ activeSchedule.id }}</span>
                <span>{{ formatStatus(activeSchedule.status) }}</span>
              </div>

              <h3>{{ activeSchedule.title }}</h3>
              <p class="detail-description">{{ activeSchedule.description || '설명이 등록되지 않았습니다.' }}</p>

              <dl class="detail-grid">
                <div>
                  <dt>시작</dt>
                  <dd>{{ formatDateTime(activeSchedule.startAt) }}</dd>
                </div>
                <div>
                  <dt>종료</dt>
                  <dd>{{ formatDateTime(activeSchedule.endAt) }}</dd>
                </div>
                <div>
                  <dt>종일 여부</dt>
                  <dd>{{ activeSchedule.allDay ? '하루 종일' : '시간 지정' }}</dd>
                </div>
                <div>
                  <dt>최근 수정</dt>
                  <dd>{{ formatDateTime(activeSchedule.updatedAt) }}</dd>
                </div>
              </dl>
            </div>

            <div v-else class="empty-card">
              <strong>아직 선택된 일정이 없습니다.</strong>
              <p>위 일정 보드에서 카드를 눌러 상세를 확인해 보세요.</p>
            </div>
          </article>

          <article class="panel editor-panel">
            <div class="panel-header">
              <div>
                <p class="panel-kicker">Editor</p>
                <h2>{{ scheduleEditorHeading }}</h2>
                <p class="panel-description">{{ scheduleEditorDescription }}</p>
              </div>

              <div class="panel-actions">
                <button
                  class="chip"
                  :class="{ 'chip--active': scheduleMode === 'create' }"
                  type="button"
                  @click="prepareScheduleCreateMode"
                >
                  새 일정
                </button>
                <button
                  class="chip"
                  :class="{ 'chip--active': scheduleMode === 'edit' }"
                  type="button"
                  :disabled="!activeSchedule"
                  @click="prepareScheduleEditMode"
                >
                  선택 일정 수정
                </button>
              </div>
            </div>

            <form class="editor-form" @submit.prevent="submitSchedule">
              <label class="field">
                <span>일정 제목</span>
                <input
                  v-model="scheduleForm.title"
                  type="text"
                  maxlength="255"
                  placeholder="예: 월간 운영 리뷰"
                />
              </label>

              <label class="field">
                <span>설명</span>
                <textarea
                  v-model="scheduleForm.description"
                  rows="5"
                  placeholder="회의 목적, 준비 자료, 공유해야 할 내용을 적어 주세요."
                />
              </label>

              <div class="date-grid">
                <label class="field field--compact">
                  <span>시작 일시</span>
                  <input v-model="scheduleForm.startAt" type="datetime-local" />
                </label>

                <label class="field field--compact">
                  <span>종료 일시</span>
                  <input v-model="scheduleForm.endAt" type="datetime-local" />
                </label>
              </div>

              <div class="inline-controls">
                <label class="toggle-field">
                  <input v-model="scheduleForm.allDay" type="checkbox" />
                  <span>하루 종일 일정</span>
                </label>

                <label class="field field--compact">
                  <span>상태</span>
                  <select v-model="scheduleForm.status">
                    <option value="PLANNED">예정</option>
                    <option value="IN_PROGRESS">진행 중</option>
                    <option value="DONE">완료</option>
                    <option value="CANCELED">취소</option>
                  </select>
                </label>
              </div>

              <div class="editor-meta">
                <span>제목 {{ titleLength }}/255</span>
                <span>{{ activeTeam ? `${activeTeam.name} 팀 일정` : '팀을 먼저 선택해 주세요' }}</span>
              </div>

              <div class="editor-submit">
                <button
                  class="button button--primary"
                  type="submit"
                  :disabled="!activeTeam || isSubmittingSchedule"
                >
                  {{
                    isSubmittingSchedule
                      ? '저장 중...'
                      : scheduleMode === 'create'
                        ? '일정 등록'
                        : '일정 수정 저장'
                  }}
                </button>

                <button
                  class="button button--secondary"
                  type="button"
                  :disabled="isSubmittingSchedule || scheduleMode === 'create'"
                  @click="prepareScheduleCreateMode"
                >
                  새 일정 모드
                </button>

                <button
                  class="button button--danger"
                  type="button"
                  :disabled="!activeSchedule || isSubmittingSchedule"
                  @click="removeSelectedSchedule"
                >
                  선택 일정 삭제
                </button>
              </div>
            </form>
          </article>
        </section>
      </main>
    </section>
  </div>
</template>

<style scoped>
.app-shell {
  display: grid;
  gap: 1.5rem;
}

.hero {
  display: grid;
  gap: 1.5rem;
  padding: 2rem;
  border: 1px solid var(--line-soft);
  border-radius: 34px;
  background:
    radial-gradient(circle at top left, rgba(255, 197, 113, 0.28), transparent 34%),
    radial-gradient(circle at bottom right, rgba(29, 120, 151, 0.18), transparent 28%),
    linear-gradient(140deg, rgba(255, 252, 244, 0.96), rgba(255, 255, 255, 0.92));
  box-shadow: 0 32px 80px rgba(78, 57, 24, 0.12);
}

.hero-copy {
  display: grid;
  gap: 0.8rem;
}

.hero-copy h1 {
  max-width: 18ch;
  margin-top: 0.45rem;
  color: var(--ink-strong);
  font-size: clamp(2.9rem, 5vw, 5.2rem);
  line-height: 0.92;
  letter-spacing: -0.075em;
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
.team-card p,
.schedule-card p,
.detail-description,
.empty-card p,
.member-card p,
.user-card p {
  color: var(--ink-muted);
}

.hero-description {
  max-width: 90ch;
  font-size: 1.02rem;
}

.hero-stats {
  display: grid;
  gap: 1rem;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  align-items: stretch;
}

.stat-card {
  display: grid;
  align-content: start;
  gap: 0.4rem;
  min-height: 148px;
  padding: 1.2rem;
  border: 1px solid rgba(117, 81, 24, 0.12);
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.76);
  backdrop-filter: blur(18px);
}

.stat-value {
  display: block;
  margin-top: 0.55rem;
  color: var(--ink-strong);
  font-size: 2rem;
  font-weight: 700;
  letter-spacing: -0.06em;
}

.status-banner {
  padding: 0.95rem 1.1rem;
  border-radius: 18px;
  font-weight: 600;
}

.status-banner--success {
  color: #24571d;
  background: rgba(146, 224, 133, 0.2);
  border: 1px solid rgba(90, 171, 81, 0.22);
}

.status-banner--error {
  color: #7a2c24;
  background: rgba(255, 166, 151, 0.18);
  border: 1px solid rgba(199, 84, 62, 0.22);
}

.board-layout {
  display: grid;
  gap: 1.5rem;
}

.panel {
  padding: 1.35rem;
  border: 1px solid var(--line-soft);
  border-radius: 30px;
  background: rgba(255, 255, 255, 0.84);
  box-shadow: 0 20px 60px rgba(69, 47, 22, 0.08);
  animation: rise-in 0.45s ease;
}

.sidebar,
.detail-column {
  align-self: start;
}

.sidebar-header,
.panel-header,
.section-heading,
.toolbar-row,
.team-card-top,
.schedule-card-top,
.schedule-card-footer,
.detail-meta-row,
.editor-meta {
  display: flex;
  gap: 0.9rem;
  justify-content: space-between;
  align-items: flex-start;
}

.sidebar-header h2,
.panel-header h2,
.toolbar-row h2 {
  margin-top: 0.4rem;
  color: var(--ink-strong);
  font-size: 1.65rem;
  letter-spacing: -0.04em;
}

.team-list,
.member-list,
.user-list,
.agenda-groups,
.schedule-grid,
.detail-column,
.sidebar,
.board-column {
  display: grid;
  gap: 1rem;
}

.sidebar-section {
  display: grid;
  gap: 0.8rem;
  padding-top: 0.2rem;
  border-top: 1px solid rgba(126, 91, 36, 0.1);
}

.section-count {
  color: var(--ink-faint);
  font-weight: 700;
}

.team-card,
.schedule-card {
  width: 100%;
  padding: 1rem;
  border: 1px solid rgba(112, 77, 21, 0.12);
  border-radius: 22px;
  color: inherit;
  text-align: left;
  background: rgba(255, 255, 255, 0.92);
  cursor: pointer;
  transition:
    transform 0.18s ease,
    border-color 0.18s ease,
    box-shadow 0.18s ease,
    background-color 0.18s ease;
}

.team-card:hover,
.schedule-card:hover,
.button:hover:not(:disabled),
.chip:hover:not(:disabled),
.status-chip:hover:not(:disabled) {
  transform: translateY(-2px);
}

.team-card--active,
.schedule-card--active {
  border-color: rgba(212, 97, 51, 0.46);
  background: linear-gradient(135deg, rgba(255, 244, 231, 0.95), rgba(255, 255, 255, 0.96));
  box-shadow: 0 18px 32px rgba(204, 117, 60, 0.12);
}

.team-card-top strong,
.schedule-card strong,
.schedule-detail h3,
.section-heading h3 {
  color: var(--ink-strong);
}

.team-card-top span,
.schedule-card-footer,
.schedule-time,
.detail-meta-row,
.member-role,
.agenda-group-header strong {
  color: var(--ink-faint);
}

.member-card {
  display: flex;
  justify-content: space-between;
  gap: 1rem;
  align-items: center;
  padding: 0.9rem 1rem;
  border-radius: 18px;
  background: rgba(255, 249, 242, 0.82);
  border: 1px solid rgba(116, 80, 28, 0.08);
}

.user-card {
  display: flex;
  justify-content: space-between;
  gap: 1rem;
  align-items: center;
  padding: 0.9rem 1rem;
  border-radius: 18px;
  background: rgba(247, 252, 253, 0.88);
  border: 1px solid rgba(37, 97, 124, 0.08);
}

.member-role {
  padding: 0.34rem 0.62rem;
  border-radius: 999px;
  background: rgba(236, 141, 90, 0.12);
  color: var(--accent-strong);
  font-size: 0.82rem;
  font-weight: 700;
}

.user-badge {
  padding: 0.34rem 0.62rem;
  border-radius: 999px;
  background: rgba(164, 175, 181, 0.18);
  color: var(--ink-faint);
  font-size: 0.82rem;
  font-weight: 700;
}

.user-badge--linked {
  background: rgba(71, 169, 120, 0.16);
  color: #1e6941;
}

.mini-form,
.editor-form {
  display: grid;
  gap: 1rem;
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
.field textarea,
.field select {
  width: 100%;
  padding: 0.88rem 0.95rem;
  border: 1px solid rgba(111, 80, 30, 0.14);
  border-radius: 18px;
  background: rgba(255, 251, 245, 0.96);
  color: var(--ink-strong);
  font: inherit;
  transition:
    border-color 0.18s ease,
    box-shadow 0.18s ease,
    transform 0.18s ease;
}

.field textarea {
  resize: vertical;
}

.field input:focus,
.field textarea:focus,
.field select:focus {
  outline: none;
  border-color: rgba(222, 110, 55, 0.5);
  box-shadow: 0 0 0 6px rgba(241, 147, 96, 0.12);
  transform: translateY(-1px);
}

.field--compact span {
  font-size: 0.9rem;
}

.toolbar-panel {
  display: grid;
  gap: 1rem;
}

.toolbar-grid,
.preset-row,
.status-filter-row,
.panel-actions,
.date-grid,
.inline-controls,
.editor-submit {
  display: flex;
  gap: 0.75rem;
  flex-wrap: wrap;
}

.chip,
.status-chip {
  border: 1px solid rgba(103, 74, 31, 0.14);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.9);
  color: var(--ink-soft);
  font: inherit;
  font-weight: 700;
  cursor: pointer;
  transition:
    transform 0.18s ease,
    border-color 0.18s ease,
    background-color 0.18s ease;
}

.chip {
  padding: 0.7rem 0.95rem;
}

.status-chip {
  display: inline-flex;
  gap: 0.6rem;
  align-items: center;
  padding: 0.72rem 0.92rem;
}

.chip--active,
.status-chip--active {
  border-color: transparent;
  color: white;
  background: linear-gradient(135deg, #e7773a, #cf4c29);
}

.agenda-group {
  display: grid;
  gap: 0.8rem;
}

.agenda-group + .agenda-group {
  padding-top: 0.7rem;
  border-top: 1px solid rgba(116, 80, 28, 0.08);
}

.agenda-date {
  color: var(--accent-strong);
  font-size: 0.9rem;
  font-weight: 700;
}

.schedule-grid {
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
}

.status-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 0.38rem 0.7rem;
  border-radius: 999px;
  font-size: 0.8rem;
  font-weight: 700;
}

.status-badge--planned {
  color: #a85a17;
  background: rgba(245, 178, 91, 0.18);
}

.status-badge--in-progress {
  color: #165986;
  background: rgba(106, 176, 233, 0.2);
}

.status-badge--done {
  color: #25602c;
  background: rgba(129, 209, 133, 0.22);
}

.status-badge--canceled {
  color: #8e2b24;
  background: rgba(238, 133, 118, 0.2);
}

.detail-panel,
.editor-panel {
  height: 100%;
}

.schedule-detail {
  display: grid;
  gap: 1rem;
}

.schedule-detail h3 {
  font-size: 1.9rem;
  line-height: 1.08;
  letter-spacing: -0.04em;
}

.detail-description {
  white-space: pre-wrap;
}

.detail-grid {
  display: grid;
  gap: 0.85rem;
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.detail-grid div {
  display: grid;
  gap: 0.2rem;
  padding: 0.9rem;
  border-radius: 20px;
  background: rgba(255, 248, 239, 0.82);
}

.detail-grid dt {
  color: var(--ink-faint);
  font-size: 0.84rem;
  font-weight: 700;
}

.detail-grid dd {
  color: var(--ink-strong);
  font-weight: 600;
}

.toggle-field {
  display: inline-flex;
  gap: 0.6rem;
  align-items: center;
  padding: 0.8rem 0.95rem;
  border-radius: 18px;
  background: rgba(255, 249, 241, 0.88);
  color: var(--ink-soft);
  font-weight: 600;
}

.toggle-field input {
  inline-size: 1rem;
  block-size: 1rem;
}

.button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: 46px;
  padding: 0.8rem 1.08rem;
  border: 0;
  border-radius: 999px;
  font: inherit;
  font-weight: 700;
  cursor: pointer;
  transition:
    transform 0.18s ease,
    box-shadow 0.18s ease,
    opacity 0.18s ease;
}

.button:disabled,
.chip:disabled {
  cursor: not-allowed;
  opacity: 0.5;
}

.button--primary {
  color: white;
  background: linear-gradient(135deg, #14556e, #0f7f8d);
  box-shadow: 0 14px 30px rgba(19, 91, 114, 0.22);
}

.button--secondary {
  color: var(--ink-soft);
  background: rgba(255, 245, 229, 0.86);
  border: 1px solid rgba(128, 91, 34, 0.12);
}

.button--danger {
  color: #8f261d;
  background: rgba(255, 220, 210, 0.82);
}

.button--small {
  min-height: 40px;
  padding-inline: 0.95rem;
}

.empty-card {
  display: grid;
  gap: 0.45rem;
  padding: 1.1rem;
  border: 1px dashed rgba(126, 87, 28, 0.2);
  border-radius: 22px;
  background: rgba(255, 250, 243, 0.75);
}

.empty-card strong {
  color: var(--ink-strong);
}

.empty-card--compact {
  padding: 0.9rem;
}

@media (min-width: 1180px) {
  .hero {
    grid-template-columns: minmax(0, 1fr);
    gap: 2rem;
  }

  .board-layout {
    grid-template-columns: 300px minmax(0, 1fr);
    align-items: start;
  }

  .sidebar {
    position: sticky;
    top: 1.1rem;
  }

  .detail-column {
    grid-template-columns: minmax(0, 0.8fr) minmax(0, 1.2fr);
    align-items: start;
  }
}

@media (max-width: 1360px) {
  .hero-copy h1 {
    max-width: 20ch;
  }

  .detail-column {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 960px) {
  .hero-stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .detail-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .hero,
  .panel {
    padding: 1.15rem;
    border-radius: 24px;
  }

  .hero-copy h1 {
    max-width: none;
  }

  .hero-stats {
    grid-template-columns: 1fr;
  }

  .sidebar-header,
  .panel-header,
  .toolbar-row,
  .section-heading,
  .team-card-top,
  .schedule-card-top,
  .schedule-card-footer,
  .detail-meta-row,
  .editor-meta {
    flex-direction: column;
    align-items: flex-start;
  }

  .toolbar-grid,
  .preset-row,
  .status-filter-row,
  .panel-actions,
  .date-grid,
  .inline-controls,
  .editor-submit {
    flex-direction: column;
  }

  .button,
  .chip,
  .status-chip {
    width: 100%;
  }
}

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
