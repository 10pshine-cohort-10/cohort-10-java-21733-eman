import axiosClient from './axiosClient'

export const getProfile = () => axiosClient.get('/users/profile')
export const changePassword = (passwords) => axiosClient.put('/users/change-password', passwords)
