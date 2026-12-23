import React, { useState } from 'react';
import { Loader2, Crown } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import { paymentApi } from '../api/services';
import { loadRazorpayScript } from '../utils/razorpay';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { extractErrorMessage } from '../utils/format';
import type { PlanType } from '../types';

interface Props {
  planCode: PlanType;
  label: string;
  className?: string;
  onSuccess?: () => void;
}

export const RazorpayCheckoutButton: React.FC<Props> = ({ planCode, label, className = 'btn-primary w-full', onSuccess }) => {
  const { user, refreshUser } = useAuth();
  const { success, error, info } = useToast();
  const navigate = useNavigate();
  const [processing, setProcessing] = useState(false);

  const handleCheckout = async () => {
    if (!user) {
      info('Please sign in to upgrade your plan');
      navigate('/login');
      return;
    }

    setProcessing(true);
    try {
      const sdkLoaded = await loadRazorpayScript();
      if (!sdkLoaded || !window.Razorpay) {
        setProcessing(false);
        error('Could not load Razorpay Checkout SDK. Check your internet connection or disable ad-blocker.');
        return;
      }

      const orderResp = await paymentApi.createOrder(planCode);
      const order = orderResp.data.data;

      const rzp = new window.Razorpay({
        key: order.razorpayKeyId,
        amount: order.amountPaise,
        currency: order.currency,
        name: 'JobConnect',
        description: order.planName,
        order_id: order.orderId,
        prefill: {
          name: order.userName,
          email: order.userEmail,
          contact: order.userPhone || undefined,
        },
        theme: { color: '#2563eb' },
        handler: async (response) => {
          try {
            await paymentApi.verify({
              razorpayOrderId: response.razorpay_order_id,
              razorpayPaymentId: response.razorpay_payment_id,
              razorpaySignature: response.razorpay_signature,
            });
            await refreshUser();
            success('Payment verified! Welcome to JobConnect Pro.');
            onSuccess?.();
          } catch (verifyErr) {
            error(extractErrorMessage(verifyErr, 'Payment verification failed. Contact support if debited.'));
          } finally {
            setProcessing(false);
          }
        },
        modal: {
          ondismiss: () => {
            setProcessing(false);
            info('Payment cancelled');
          },
        },
      });

      rzp.on('payment.failed', (resp) => {
        setProcessing(false);
        error(resp.error?.description || 'Payment failed. Please try another method.');
      });

      rzp.open();
    } catch (err) {
      setProcessing(false);
      error(extractErrorMessage(err, 'Unable to initiate checkout.'));
    }
  };

  return (
    <button onClick={handleCheckout} disabled={processing} className={className}>
      {processing ? <Loader2 className="h-4 w-4 animate-spin" /> : <Crown className="h-4 w-4" />}
      {processing ? 'Opening Razorpay…' : label}
    </button>
  );
};
