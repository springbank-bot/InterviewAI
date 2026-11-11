import axios from 'axios'
import { TOKEN_KEY, useAuth } from '../stores/auth'

const http = axios.create({
    baseURL: '/api',
    timeout: 120000,
})

http.interceptors.request.use((config) => {
    const isAuthRequest = ['/auth/login', '/auth/register']
        .includes(config.url)

    if (!isAuthRequest) {
        const token = localStorage.getItem(TOKEN_KEY)

        if (token) {
            config.headers.Authorization = `Bearer ${token}`
        }
    }

    return config
})

http.interceptors.response.use(
    (response) => response,
    (error) => {
        const isAuthRequest = ['/auth/login', '/auth/register']
            .includes(error.config?.url)

        if (error.response?.status === 401 && !isAuthRequest) {
            useAuth().logout()
        }

        return Promise.reject(error)
    },
)

export default http