import { Icon } from "../../components/common/Icons";
import { useState, useEffect } from "react";
import { budgetAPI }   from "../../api/budgets";
import { categoryAPI } from "../../api/categories";
import AppLayout from "../../components/layout/AppLayout";
import Loading from "../../components/common/Loading";
import StatusBadge from "../../components/common/StatusBadge";

const MONTHS = ["","Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"];
const DEPTS  = ["Engineering","Finance","Marketing","Operations","HR","Sales","Legal","Product"];

export default function AdminBudgets() {
  const [budgets, setBudgets] = useState([]);
  const [cats, setCats]       = useState([]);
  const [loading, setLoad]    = useState(true);
  const [show, setShow]       = useState(false);
  const [msg, setMsg]         = useState("");
  const [loadError, setLoadError] = useState("");
  const [formError, setFormError] = useState("");
  const [saving, setSaving] = useState(false);
  const now = new Date();
  const [form, setForm] = useState({ department:"Engineering", categoryId:"", financialYear:now.getFullYear(), month:now.getMonth()+1, allocatedAmount:"" });

  const load = async () => {
    setLoad(true);
    setLoadError("");
    try {
      const [budgetResponse, categoryResponse] = await Promise.all([
        budgetAPI.getAll(),
        categoryAPI.getActive(),
      ]);
      setBudgets(budgetResponse.data?.data || []);
      setCats(categoryResponse.data?.data || []);
    } catch (error) {
      setLoadError(error.response?.data?.message || "Failed to load budgets and categories.");
    } finally {
      setLoad(false);
    }
  };
  useEffect(()=>{ void load(); },[]);

  const save = async (event) => {
    event.preventDefault();
    if (saving) return;

    const categoryId = Number(form.categoryId);
    const category = cats.find(c => Number(c.id) === categoryId);
    const allocatedAmount = Number(form.allocatedAmount);
    if (!category) {
      setFormError("Select an active category for this budget.");
      return;
    }
    if (!Number.isFinite(allocatedAmount) || allocatedAmount <= 0) {
      setFormError("Enter an allocated amount greater than zero.");
      return;
    }

    setSaving(true);
    setFormError("");
    try {
      await budgetAPI.create({
        department: form.department,
        categoryId,
        categoryName: category.name,
        financialYear: Number(form.financialYear),
        month: Number(form.month),
        allocatedAmount,
      });
      setMsg("Budget created successfully.");
      setShow(false);
      await load();
      setTimeout(() => setMsg(""), 3000);
    } catch (error) {
      setFormError(error.response?.data?.message || "Failed to create budget. Please try again.");
    } finally {
      setSaving(false);
    }
  };

  return (
    <AppLayout title="Budget Admin">
      {msg && <div className="alert alert-success" style={{position:"fixed",top:80,right:24,zIndex:999}}> {msg}</div>}
      {loadError && <div className="alert alert-error" role="alert">{loadError}</div>}
      <div className="card">
        <div className="card-header">
          <div><div className="card-title"> All Budgets</div>
            <div className="card-subtitle">{budgets.length} budgets  all departments</div></div>
          <button className="btn btn-primary" disabled={loading} onClick={()=>{setFormError(cats.length ? "" : "No active categories are available. Create a category first.");setShow(true);}}> Create Budget</button>
        </div>
        {loading ? <Loading /> : budgets.length===0 ? (
          <div className="empty-state"><div className="empty-icon"><Icon name="chart" size={48} style={{opacity:0.35}} /></div><div className="empty-text">No budgets yet</div></div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead><tr><th>Dept</th><th>Category</th><th>Period</th><th>Allocated</th><th>Spent</th><th>Remaining</th><th>Utilization</th><th>Status</th></tr></thead>
              <tbody>
                {budgets.map(b=>(
                  <tr key={b.id}>
                    <td style={{fontWeight:700}}>{b.department}</td>
                    <td>{b.categoryName}</td>
                    <td>{MONTHS[b.month]} {b.financialYear}</td>
                    <td>{Number(b.allocatedAmount).toLocaleString("en-IN")}</td>
                    <td style={{fontWeight:600}}>{Number(b.spentAmount).toLocaleString("en-IN")}</td>
                    <td style={{color:Number(b.remainingAmount)<0?"var(--accent-red)":"var(--accent-green)"}}>{Number(b.remainingAmount).toLocaleString("en-IN")}</td>
                    <td>
                      <div style={{display:"flex",alignItems:"center",gap:8}}>
                        <div className="progress-bar" style={{width:70}}>
                          <div className={`progress-fill ${b.status?.toLowerCase()}`} style={{width:`${Math.min(Number(b.utilizationPercentage),100)}%`}}/>
                        </div>
                        <span style={{fontSize:12}}>{Number(b.utilizationPercentage).toFixed(1)}%</span>
                      </div>
                    </td>
                    <td><StatusBadge status={b.status}/></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
      {show && (
        <div className="modal-overlay" onClick={()=>{if(!saving){setShow(false);setFormError("");}}}>
          <div className="modal" onClick={e=>e.stopPropagation()}>
            <div className="modal-title">Create Budget</div>
            <form onSubmit={save}>
            <div style={{display:"flex",flexDirection:"column",gap:14}}>
              {formError && <div className="alert alert-error" role="alert">{formError}</div>}
              <div className="form-group"><label className="form-label">Department</label>
                <select className="form-select" value={form.department} required onChange={e=>setForm(p=>({...p,department:e.target.value}))}>
                  {DEPTS.map(d=><option key={d}>{d}</option>)}</select></div>
              <div className="form-group"><label className="form-label">Category</label>
                <select className="form-select" value={form.categoryId} required onChange={e=>setForm(p=>({...p,categoryId:e.target.value}))}>
                  <option value="">Select</option>
                  {cats.map(c=><option key={c.id} value={c.id}>{c.icon} {c.name}</option>)}</select></div>
              <div style={{display:"grid",gridTemplateColumns:"1fr 1fr",gap:12}}>
                <div className="form-group"><label className="form-label">Month</label>
                  <select className="form-select" value={form.month} required onChange={e=>setForm(p=>({...p,month:Number(e.target.value)}))}>
                    {MONTHS.slice(1).map((m,i)=><option key={i+1} value={i+1}>{m}</option>)}</select></div>
                <div className="form-group"><label className="form-label">Year</label>
                  <input className="form-input" type="number" min="2020" value={form.financialYear} required onChange={e=>setForm(p=>({...p,financialYear:Number(e.target.value)}))} /></div>
              </div>
              <div className="form-group"><label className="form-label">Allocated Amount (Rs.)</label>
                <input className="form-input" type="number" min="0.01" step="0.01" value={form.allocatedAmount} required onChange={e=>setForm(p=>({...p,allocatedAmount:e.target.value}))}/></div>
            </div>
            <div className="modal-footer">
              <button type="button" className="btn btn-ghost" disabled={saving} onClick={()=>{setShow(false);setFormError("");}}>Cancel</button>
              <button type="submit" className="btn btn-primary" disabled={saving || cats.length===0}>{saving ? "Creating..." : "Create"}</button>
            </div>
            </form>
          </div>
        </div>
      )}
    </AppLayout>
  );
}