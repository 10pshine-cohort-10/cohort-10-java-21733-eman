import { useId, useLayoutEffect, useRef } from 'react'

export default function Modal({ title, onClose, dismissible = true, children }) {
  const titleId = useId()
  const dialogRef = useRef(null)

  // A native modal dialog moves focus inside, traps Tab, makes the page inert
  // and restores focus to the opener when it closes.
  useLayoutEffect(() => {
    const dialog = dialogRef.current
    dialog.showModal()
    return () => dialog.close()
  }, [])

  const dismiss = () => {
    if (dismissible) onClose()
  }

  // Fallback for browsers that ignore closedby: if a native close slips through while locked, reopen.
  const keepOpenWhileLocked = (event) => {
    if (!dismissible && !event.currentTarget.open) event.currentTarget.showModal()
  }

  return (
    <dialog
      ref={dialogRef}
      className="modal"
      aria-labelledby={titleId}
      closedby={dismissible ? 'closerequest' : 'none'}
      onCancel={(event) => {
        event.preventDefault()
        dismiss()
      }}
      onClose={keepOpenWhileLocked}
      onMouseDown={(event) => {
        if (event.target !== event.currentTarget) return
        // A press on the dialog's own scrollbar is inside its box; only presses outside dismiss.
        const { left, right, top, bottom } = event.currentTarget.getBoundingClientRect()
        const outside =
            event.clientX < left || event.clientX > right || event.clientY < top || event.clientY > bottom
        if (outside) dismiss()
      }}
    >
      <div className="modal-content">
        <h2 id={titleId}>{title}</h2>
        {children}
      </div>
    </dialog>
  )
}
