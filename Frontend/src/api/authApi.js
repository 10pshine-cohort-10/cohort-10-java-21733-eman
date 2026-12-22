import axiosClient from './axiosClient'

export const login = (credentials) => axiosClient.post('/auth/login', credentials)
export const register = (details) => axiosClient.post('/auth/register', details)
