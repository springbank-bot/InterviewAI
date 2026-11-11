import { computed, ref } from 'vue'

export const TOKEN_KEY = 'interview_ai_token'
export const USER_KEY = 'interview_ai_user'

const token = ref(localStorage.getItem(TOKEN_KEY) || '')
function readUser() {
    try { return JSON.parse(localStorage.getItem(USER_KEY) || 'null') }
    catch { localStorage.removeItem(USER_KEY); return null }
}
const user = ref(readUser())

export function useAuth() {
    const isLoggedIn = computed(() => Boolean(token.value))

    function setToken(value) {
        localStorage.setItem(TOKEN_KEY, value)
        token.value = value
    }

    function setUser(value) {
        localStorage.setItem(USER_KEY, JSON.stringify(value))
        user.value = value
    }

    function logout() {
        localStorage.removeItem(TOKEN_KEY)
        localStorage.removeItem(USER_KEY)
        token.value = ''
        user.value = null
    }

    return {
        token,
        user,
        isLoggedIn,
        setToken,
        setUser,
        logout,
    }
}
