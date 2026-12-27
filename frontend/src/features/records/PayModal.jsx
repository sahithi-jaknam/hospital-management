import { CircleAlert, Info } from 'lucide-react'
import { api } from '../../api/client.js'
import { Button, Input, Modal, useToast } from '../../components'
import { formatDate, formatMoney } from '../../lib/format.js'
import { useForm } from '../../lib/useForm.js'
import { METHOD_LABELS } from './paymentMethods.js'

const validate = ({ method }) => (method ? {} : { method: 'Choose how to pay' })

/** Mock payment. It never asks for card details. */
export default function PayModal({ payment, onClose, onChanged }) {
  const toast = useToast()
  const form = useForm({ method: '' }, validate, async (values) => {
    try {
      const paid = await api.post(`/patient/payments/${payment.id}/pay`, values)
      toast.success(`Paid ${formatMoney(paid.amount)}. Reference: ${paid.transactionRef}`)
    } catch (error) {
      // Only a refused payment means the list is out of date; other errors can be retried here
      if (error.status !== 409) throw error
      toast.error(error.message)
    }
    onChanged()
    onClose()
  })
  const close = () => !form.submitting && onClose()

  return (
    <Modal
      open
      title="Pay for your visit"
      onClose={close}
      footer={
        <>
          <Button variant="secondary" onClick={close} disabled={form.submitting}>
            Cancel
          </Button>
          <Button type="submit" form="records-pay-form" loading={form.submitting}>
            Pay {formatMoney(payment.amount)}
          </Button>
        </>
      }
    >
      <form id="records-pay-form" className="records-pay" onSubmit={form.submit} noValidate>
        {form.formError && (
          <p className="form-error" role="alert">
            <CircleAlert size={18} aria-hidden="true" />
            {form.formError}
          </p>
        )}
        <p>
          {payment.treatmentName ?? 'Consultation'} with <strong>{payment.doctorName}</strong> on{' '}
          {formatDate(payment.visitDate)}
        </p>
        <Input label="Payment method" as="select" {...form.field('method')}>
          <option value="">Choose a method</option>
          {['CARD', 'UPI'].map((method) => (
            <option key={method} value={method}>
              {METHOD_LABELS[method]}
            </option>
          ))}
        </Input>
        <p className="records-demo">
          <Info size={17} aria-hidden="true" />
          This is a demo. No real money is taken.
        </p>
      </form>
    </Modal>
  )
}
