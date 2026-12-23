import React from 'react'
import { Routes, Route } from 'react-router-dom'
import Home from '../pages/Home'
import About from '../pages/About'
import Services from '../pages/Services'
import Industries from '../pages/Industries'
import Careers from '../pages/Careers'
import CareerApplication from '../pages/CareerApplication'
import Contact from '../pages/Contact'
import Login from '../pages/Login'
import Register from '../pages/Register'
import ForgotPassword from '../pages/ForgotPassword'
import VerifyOTP from '../pages/VerifyOTP'
import ResetPassword from '../pages/ResetPassword'
import MyApplications from '../pages/MyApplications'
import ApplicantDocumentUpload from '../pages/ApplicantDocumentUpload'
import ProtectedRoute from '../components/auth/ProtectedRoute'
import AdminLayout from '../components/admin/AdminLayout'
import AdminDashboard from '../pages/admin/AdminDashboard'
import AdminJobs from '../pages/admin/AdminJobs'
import AdminApplications from '../pages/admin/AdminApplications'
import AdminDocumentVerification from '../pages/admin/AdminDocumentVerification'
import AdminFutureCandidates from '../pages/admin/AdminFutureCandidates'
import AdminApplicants from '../pages/admin/AdminApplicants'
import AdminContactQueries from '../pages/admin/AdminContactQueries'
import AdminSupervisors from '../pages/admin/AdminSupervisors'
import AdminGuards from '../pages/admin/AdminGuards'
import AdminAttendance from '../pages/admin/AdminAttendance'
import AdminPayroll from '../pages/admin/AdminPayroll'
import SupervisorLayout from '../components/supervisor/SupervisorLayout'
import SupervisorDashboard from '../pages/supervisor/SupervisorDashboard'
import SupervisorAttendance from '../pages/supervisor/SupervisorAttendance'
import SupervisorGuards from '../pages/supervisor/SupervisorGuards'
import SupervisorAttendanceHistory from '../pages/supervisor/SupervisorAttendanceHistory'

export const AppRoutes = () => {
  return (
    <Routes>
      <Route path="/" element={<Home />} />
      <Route path="/about" element={<About />} />
      <Route path="/services" element={<Services />} />
      <Route path="/industries" element={<Industries />} />
      <Route path="/careers" element={<Careers />} />
      <Route path="/careers/apply/:jobId" element={<CareerApplication />} />
      <Route path="/contact" element={<Contact />} />
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route path="/forgot-password" element={<ForgotPassword />} />
      <Route path="/verify-otp" element={<VerifyOTP />} />
      <Route path="/reset-password" element={<ResetPassword />} />
      <Route
        path="/my-applications"
        element={
          <ProtectedRoute allowedRoles={['APPLICANT']}>
            <MyApplications />
          </ProtectedRoute>
        }
      />
      <Route
        path="/my-applications/:applicationId/documents"
        element={
          <ProtectedRoute allowedRoles={['APPLICANT']}>
            <ApplicantDocumentUpload />
          </ProtectedRoute>
        }
      />

      {/* Admin routes protected by ROLE_ADMIN */}
      <Route
        path="/admin"
        element={
          <ProtectedRoute allowedRoles={['ADMIN']}>
            <AdminLayout />
          </ProtectedRoute>
        }
      >
        <Route index element={<AdminDashboard />} />
        <Route path="jobs" element={<AdminJobs />} />
        <Route path="applications" element={<AdminApplications />} />
        <Route path="document-verification" element={<AdminDocumentVerification />} />
        <Route path="future-candidates" element={<AdminFutureCandidates />} />
        <Route path="applicants" element={<AdminApplicants />} />
        <Route path="contact-queries" element={<AdminContactQueries />} />
        <Route path="supervisors" element={<AdminSupervisors />} />
        <Route path="guards" element={<AdminGuards />} />
        <Route path="attendance" element={<AdminAttendance />} />
        <Route path="payroll" element={<AdminPayroll />} />
      </Route>

      {/* Supervisor routes protected by ROLE_SUPERVISOR */}
      <Route
        path="/supervisor"
        element={
          <ProtectedRoute allowedRoles={['SUPERVISOR']}>
            <SupervisorLayout />
          </ProtectedRoute>
        }
      >
        <Route index element={<SupervisorDashboard />} />
        <Route path="attendance" element={<SupervisorAttendance />} />
        <Route path="guards" element={<SupervisorGuards />} />
        <Route path="history" element={<SupervisorAttendanceHistory />} />
      </Route>

      <Route path="*" element={<Home />} />
    </Routes>
  )
}

export default AppRoutes
