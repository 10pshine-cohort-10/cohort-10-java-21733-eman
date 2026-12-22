import axiosClient from './axiosClient'

export const getContacts = ({ search, page, size }) =>
  axiosClient.get('/contacts', { params: { search: search || undefined, page, size } })

export const createContact = (contact) => axiosClient.post('/contacts', contact)
export const updateContact = (id, contact) => axiosClient.put(`/contacts/${id}`, contact)
export const deleteContact = (id) => axiosClient.delete(`/contacts/${id}`)
