export type QuotationStatus = 'DRAFT' | 'SENT' | 'ACCEPTED' | 'REJECTED' | 'EXPIRED';
export type InvoiceStatus = 'DRAFT' | 'ISSUED' | 'PARTIALLY_PAID' | 'PAID' | 'OVERDUE' | 'CANCELLED';

export interface LineItemRequest {
  productId?: number | null;
  itemName: string;
  description?: string | null;
  quantity: number;
  unitPrice: number;
  taxRate?: number | null;
  discountAmount?: number | null;
}

export interface LineItem extends LineItemRequest {
  id?: number;
  subtotal?: number;
  taxAmount?: number;
  total?: number;
  lineTotal?: number;
}

export interface Quotation {
  id: number;
  quotationNumber: string;
  companyId: number | null;
  companyName?: string | null;
  contactId: number | null;
  dealId: number | null;
  status: QuotationStatus;
  validUntil: string | null;
  notes: string | null;
  items: LineItem[];
  subtotal: number;
  discountAmount: number;
  taxAmount: number;
  totalAmount: number;
  createdAt: string;
}

export interface QuotationRequest {
  companyId?: number | null;
  contactId?: number | null;
  dealId?: number | null;
  validUntil?: string | null;
  notes?: string | null;
  items: LineItemRequest[];
}

export interface Invoice {
  id: number;
  invoiceNumber: string;
  quotationId: number | null;
  companyId: number | null;
  companyName?: string | null;
  contactId: number | null;
  dealId: number | null;
  status: InvoiceStatus;
  issueDate: string | null;
  dueDate: string | null;
  notes: string | null;
  items: LineItem[];
  subtotal: number;
  discountAmount: number;
  taxAmount: number;
  totalAmount: number;
  amountPaid: number;
  amountDue: number;
  createdAt: string;
}

export interface InvoiceRequest {
  quotationId?: number | null;
  companyId?: number | null;
  contactId?: number | null;
  dealId?: number | null;
  issueDate?: string | null;
  dueDate?: string | null;
  notes?: string | null;
  items?: LineItemRequest[];
}
